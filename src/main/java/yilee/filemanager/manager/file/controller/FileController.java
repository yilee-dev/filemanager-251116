package yilee.filemanager.manager.file.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import yilee.filemanager.manager.file.domain.dto.FileDto;
import yilee.filemanager.manager.file.domain.dto.InstallScriptBatchRequest;
import yilee.filemanager.manager.file.domain.enums.FileType;
import yilee.filemanager.manager.file.service.FileService;
import yilee.filemanager.manager.folder.domain.dto.CursorPageResponse;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.repository.MemberRepository;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.NoSuchElementException;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FileController {
    private final FileService fileService;
    private final MemberRepository memberRepository;

    private Member resolveMemberOrNull(MemberDto principal) {
        if (principal == null) return null;
        return memberRepository.findById(principal.id())
                .orElseThrow(() -> new NoSuchElementException("member not found: " + principal.id()));
    }

    @PostMapping("/folders/{folderId}/files")
    public FileDto uploadFile(
            @PathVariable Long folderId,
            @RequestParam("file") MultipartFile multipartFile,
            @RequestParam(name = "fileType", required = false) FileType fileType,
            @RequestParam(name = "platform", required = false) String platform,
            @RequestParam(name = "processName", required = false) String processName,
            @RequestParam(name = "installPath", required = false) String installPath,
            @RequestParam(name = "commandLine", required = false) String commandLine,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Long actorId = (principal != null) ? principal.id() : null;
        return fileService.uploadFile(
                folderId,
                actorId,
                multipartFile,
                fileType,
                platform,
                processName,
                installPath,
                commandLine
        );
    }

    @GetMapping("/files/{fileId}/install-script")
    public ResponseEntity<Resource> downloadInstallScript(
            @PathVariable Long fileId,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member viewer = resolveMemberOrNull(principal);
        FileService.ScriptView view = fileService.getInstallScriptView(fileId, viewer);

        byte[] bytes = view.content().getBytes(StandardCharsets.UTF_8);
        Resource resource = new ByteArrayResource(bytes);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(view.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + view.filename() + "\"")
                .body(resource);
    }

    @PostMapping("/files/install-script/batch")
    public ResponseEntity<Resource> downloadBatchInstallScript(
            @RequestBody InstallScriptBatchRequest request,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member viewer = resolveMemberOrNull(principal);

        FileService.ScriptView view = fileService.getBatchInstallScriptView(request.fileIds(), viewer);

        byte[] bytes = view.content().getBytes(StandardCharsets.UTF_8);
        Resource resource = new ByteArrayResource(bytes);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(view.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + view.filename() + "\"")
                .body(resource);
    }

    // ===== 폴더 내 파일 리스트 =====
    // GET /api/v1/folders/{folderId}/files?cursor=&size=
    @GetMapping("/folders/{folderId}/files")
    public CursorPageResponse<FileDto> listFiles(
            @PathVariable Long folderId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) FileType fileType,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member viewer = resolveMemberOrNull(principal);
        return fileService.listFiles(folderId, viewer, fileType, cursor, size);
    }

    // ===== 파일 메타 조회 =====
    // GET /api/v1/files/{fileId}
    @GetMapping("/files/{fileId}")
    public FileDto getFileMeta(
            @PathVariable Long fileId,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member viewer = resolveMemberOrNull(principal);
        return fileService.getFileMeta(fileId, viewer);
    }

    // ===== 파일 다운로드 =====
    // GET /api/v1/files/{fileId}/download
    @GetMapping("/files/{fileId}/download")
    public ResponseEntity<Resource> downloadFile(
            @PathVariable Long fileId,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) throws IOException {
        Member viewer = resolveMemberOrNull(principal);
        FileService.FileDownloadView view;
        view = fileService.getFileDownloadView(fileId, viewer);

        Path path = view.path();
        Resource resource = new UrlResource(path.toUri());
        if (!resource.exists()) {
            throw new FileNotFoundException("Physical file not found: " + path);
        }

        String contentType = view.contentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        String encodedName = URLEncoder.encode(view.originalFilename(), StandardCharsets.UTF_8)
                .replaceAll("\\+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedName)
                .body(resource);
    }

    // ===== 파일 삭제 =====
    // DELETE /api/v1/files/{fileId}
    @DeleteMapping("/files/{fileId}")
    public ResponseEntity<Void> deleteFile(
            @PathVariable Long fileId,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member actor = resolveMemberOrNull(principal);
        fileService.deleteFile(fileId, actor);
        return ResponseEntity.noContent().build();
    }
}
