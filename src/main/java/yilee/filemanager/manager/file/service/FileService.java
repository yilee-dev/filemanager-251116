package yilee.filemanager.manager.file.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import yilee.filemanager.infra.storage.StorageService;
import yilee.filemanager.infra.storage.exception.CreateStorageException;
import yilee.filemanager.manager.file.domain.dto.FileDto;
import yilee.filemanager.manager.file.domain.entity.FileArtifact;
import yilee.filemanager.manager.file.domain.entity.FileObject;
import yilee.filemanager.manager.file.domain.enums.FileType;
import yilee.filemanager.manager.file.exception.CustomFileNotFoundException;
import yilee.filemanager.manager.file.repository.FileArtifactRepository;
import yilee.filemanager.manager.file.repository.FileRepository;
import yilee.filemanager.manager.file.service.InstallScriptService;
import yilee.filemanager.manager.folder.domain.dto.CursorPageResponse;
import yilee.filemanager.manager.folder.domain.dto.CursorResult;
import yilee.filemanager.manager.folder.domain.entity.FolderObject;
import yilee.filemanager.manager.folder.exception.FolderNotFoundException;
import yilee.filemanager.manager.folder.exception.NotEnoughPermission;
import yilee.filemanager.manager.folder.repository.FolderMetricsRepository;
import yilee.filemanager.manager.folder.repository.FolderRepository;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.repository.MemberRepository;
import yilee.filemanager.utils.PermissionChecker;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FileService {

    private final FileRepository fileRepository;
    private final FileArtifactRepository fileArtifactRepository;
    private final FolderRepository folderRepository;
    private final FolderMetricsRepository folderMetricsRepository;
    private final MemberRepository memberRepository;
    private final PermissionChecker permissionChecker;
    private final StorageService storageService;
    private final InstallScriptService installScriptService;

    /* ===============================
     *  파일 업로드
     * =============================== */
    @Transactional
    public FileDto uploadFile(
            Long folderId,
            Long actorId,
            MultipartFile multipartFile,
            FileType fileType,
            String platform,
            String processName,
            String installPath,
            String commandLine
    ) {
        if (actorId == null) {
            throw new NotEnoughPermission("LOGIN_REQUIRED");
        }

        Member actor = memberRepository.findById(actorId)
                .orElseThrow(() -> new NoSuchElementException("member not found: " + actorId));

        FolderObject folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new FolderNotFoundException("folderId=" + folderId));

        if (!permissionChecker.canUploadFile(actor, folder)) {
            throw new NotEnoughPermission("FILE_UPLOAD_DENIED");
        }

        String originalFilename = multipartFile.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Original filename is empty");
        }

        String storeFilename = storageService.generateStoreName(originalFilename);

        StorageService.StoredFile stored;
        try (InputStream in = multipartFile.getInputStream()) {
            stored = storageService.saveFileUnderFolder(folder, in, storeFilename);
        } catch (IOException e) {
            throw new CreateStorageException("File upload failed", e);
        }

        FileType effectiveType = (fileType != null) ? fileType : FileType.NORMAL;

        Integer maxVersion = fileRepository.findMaxVersion(folder.getId(), originalFilename);
        int nextVersion = (maxVersion == null ? 0 : maxVersion) + 1;

        FileObject file = FileObject.builder()
                .folder(folder)
                .ownerId(actor.getId())
                .originalFilename(originalFilename)
                .storeFilename(storeFilename)
                .storagePath(stored.relativePath())
                .fileSize(stored.size())
                .checksumSha256(stored.sha256())
                .contentType(multipartFile.getContentType())
                .fileType(effectiveType)
                .version(nextVersion)
                .uploadedAt(LocalDateTime.now())
                .build();

        file = fileRepository.save(file);

        // metrics 증가
        folderMetricsRepository.initIfAbsent(folder.getId());
        folderMetricsRepository.incDirectFile(folder.getId(), stored.size());
        folderMetricsRepository.incDescFileAncestorsOf(folder.getId(), stored.size());

        // INSTALL/UNINSTALL 이면 artifact 생성
        if (effectiveType == FileType.INSTALL || effectiveType == FileType.UNINSTALL) {
            if (platform != null || processName != null || installPath != null || commandLine != null) {
                String downloadUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/api/v1/files/{id}/download")
                        .buildAndExpand(file.getId())
                        .toUriString();

                FileArtifact artifact = FileArtifact.builder()
                        .platform(platform)
                        .processName(processName)
                        .installPath(installPath)
                        .commandLine(commandLine)
                        .checksumSha256(stored.sha256())
                        .downloadUrl(downloadUrl)
                        .build();

                artifact = fileArtifactRepository.save(artifact);
                file.setArtifact(artifact);
            }
        }

        return FileDto.from(file);
    }

    /* ===============================
     *  단일 INSTALL 스크립트
     * =============================== */
    public ScriptView getInstallScriptView(Long fileId, Member viewer) {
        FileObject file = fileRepository.findById(fileId)
                .orElseThrow(() -> new CustomFileNotFoundException("File Not found: " + fileId));

        if (!permissionChecker.canDownloadFile(viewer, file)) {
            throw new NotEnoughPermission("FILE_DOWNLOAD_DENIED");
        }

        if (file.getFileType() != FileType.INSTALL) {
            // UNINSTALL 은 별도 스펙이면 여기서 막고, 필요하면 다른 메서드로
            throw new IllegalArgumentException("INSTALL file only");
        }

        if (file.getArtifact() == null) {
            throw new IllegalStateException("No artifact info for fileId=" + fileId);
        }

        // 💡 InstallScriptService 는 “여러 파일” 기준이므로, 1개만 넘겨서 재사용
        String script = installScriptService.buildBatchInstallScript(List.of(file));

        String filename = "install-" + fileId + ".bat";        // 현재 로직은 Windows 배치 기준
        String contentType = "application/octet-stream";

        return new ScriptView(filename, contentType, script);
    }

    /* ===============================
     *  배치 INSTALL 스크립트
     * =============================== */
    public ScriptView getBatchInstallScriptView(List<Long> fileIds, Member viewer) {
        if (fileIds == null || fileIds.isEmpty()) {
            throw new IllegalArgumentException("fileIds must not be empty");
        }

        List<FileObject> files = fileRepository.findAllById(fileIds);
        if (files.isEmpty()) {
            throw new CustomFileNotFoundException("No files found for given ids");
        }

        // 권한, 타입, artifact 체크
        for (FileObject f : files) {
            if (!permissionChecker.canDownloadFile(viewer, f)) {
                throw new NotEnoughPermission("FILE_DOWNLOAD_DENIED: fileId=" + f.getId());
            }
            if (f.getFileType() != FileType.INSTALL) {
                throw new IllegalArgumentException("INSTALL file only: fileId=" + f.getId());
            }
            if (f.getArtifact() == null) {
                throw new IllegalStateException("No artifact info for fileId=" + f.getId());
            }
        }

        String script = installScriptService.buildBatchInstallScript(files);

        String filename = "install-batch-" + System.currentTimeMillis() + ".bat";
        String contentType = "application/octet-stream";

        return new ScriptView(filename, contentType, script);
    }

    /* ===============================
     *  파일 리스트
     * =============================== */
    public CursorPageResponse<FileDto> listFiles(
            Long folderId,
            Member viewer,
            FileType fileType,
            Long cursor,
            int size
    ) {
        FolderObject folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new FolderNotFoundException("folderId=" + folderId));

        if (!permissionChecker.canReadFolder(viewer, folder)) {
            throw new NotEnoughPermission("FOLDER_READ_DENIED");
        }

        CursorResult<FileDto> result = fileRepository.findByFolder(folderId, fileType, cursor, size);

        return new CursorPageResponse<>(
                result.items(),
                result.nextCursor(),
                result.hasNextCursor(),
                result.items().size()
        );
    }

    /* ===============================
     *  파일 메타 조회
     * =============================== */
    public FileDto getFileMeta(Long fileId, Member viewer) {
        FileObject file = fileRepository.findById(fileId)
                .orElseThrow(() -> new CustomFileNotFoundException("File Not found: " + fileId));

        if (!permissionChecker.canDownloadFile(viewer, file)) {
            throw new NotEnoughPermission("FILE_READ_DENIED");
        }

        return FileDto.from(file);
    }

    /* ===============================
     *  파일 다운로드 정보
     * =============================== */
    public FileDownloadView getFileDownloadView(Long fileId, Member viewer) {
        FileObject file = fileRepository.findById(fileId)
                .orElseThrow(() -> new CustomFileNotFoundException("File Not found: " + fileId));

        if (!permissionChecker.canDownloadFile(viewer, file)) {
            throw new NotEnoughPermission("FILE_DOWNLOAD_DENIED");
        }

        Path path = storageService.resolveFilePath(file);

        return new FileDownloadView(
                file.getOriginalFilename(),
                file.getContentType(),
                path
        );
    }

    /* ===============================
     *  파일 삭제
     * =============================== */
    @Transactional
    public void deleteFile(Long fileId, Member actor) {
        if (actor == null) {
            throw new NotEnoughPermission("LOGIN_REQUIRED");
        }

        FileObject file = fileRepository.findById(fileId)
                .orElseThrow(() -> new CustomFileNotFoundException("File Not found: " + fileId));

        if (!permissionChecker.canDeleteFile(actor, file)) {
            throw new NotEnoughPermission("FILE_DELETE_DENIED");
        }

        if (file.isDeleted()) {
            return;
        }

        Long folderId = file.getFolder().getId();
        long size = file.getFileSize();

        file.markDeleted();

        folderMetricsRepository.decDirectFile(folderId, size);
        folderMetricsRepository.decDescFileAncestorsOf(folderId, size);

        // 실제 물리 파일 삭제는 정책에 따라 추가
    }

    /* ===============================
     *  View DTO
     * =============================== */
    public record ScriptView(
            String filename,
            String contentType,
            String content
    ) {}

    public record FileDownloadView(
            String originalFilename,
            String contentType,
            Path path
    ) {}
}
