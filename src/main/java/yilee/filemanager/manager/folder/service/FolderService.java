package yilee.filemanager.manager.folder.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import yilee.filemanager.infra.storage.StorageService;
import yilee.filemanager.manager.folder.domain.dto.*;
import yilee.filemanager.manager.folder.domain.entity.FolderMetrics;
import yilee.filemanager.manager.folder.domain.entity.FolderObject;
import yilee.filemanager.manager.folder.domain.enums.FolderScope;
import yilee.filemanager.manager.folder.exception.DuplicateFolderNameException;
import yilee.filemanager.manager.folder.exception.FolderNotFoundException;
import yilee.filemanager.manager.folder.exception.NotEnoughPermission;
import yilee.filemanager.manager.folder.repository.FolderClosureRepository;
import yilee.filemanager.manager.folder.repository.FolderMetricsRepository;
import yilee.filemanager.manager.folder.repository.FolderRepository;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.repository.MemberRepository;
import yilee.filemanager.utils.PermissionChecker;

import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FolderService {
    private final FolderRepository folderRepository;
    private final FolderMetricsRepository folderMetricsRepository;
    private final FolderClosureRepository folderClosureRepository;
    private final MemberRepository memberRepository;
    private final PermissionChecker permissionChecker;
    private final StorageService storageService;

    public FolderObject getRootFolderOrThrow() {
        return folderRepository.findByParentIsNull()
                .orElseThrow(() -> new IllegalStateException("Root folder not initialized"));
    }

    @Transactional
    public FolderDto createFolder(CreateFolderRequest req, Long creatorId) {
        if (creatorId == null) {
            throw new NotEnoughPermission("LOGIN_REQUIRED");
        }

        Member creator = memberRepository.findById(creatorId)
                .orElseThrow(() -> new NoSuchElementException("creator not found: " + creatorId));

        FolderObject parent = folderRepository.findById(req.parentId())
                .orElseThrow(() -> new FolderNotFoundException("parentId=" + req.parentId()));

        if (!permissionChecker.canCreateFolder(creator, parent)) {
            throw new NotEnoughPermission("Not enough permission to create folder");
        }

        FolderScope scope = (req.scope() != null) ? req.scope() : FolderScope.SHARED;

        FolderObject folder;
        try {
            folder = folderRepository.save(FolderObject.builder()
                    .name(req.name())
                    .parent(parent)
                    .scope(scope)
                    .ownerId(creator.getId())
                    .build());
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateFolderNameException("Folder name duplicated under same parent");
        }

        // closure / metrics
        folderClosureRepository.insertSelf(folder.getId());
        folderMetricsRepository.initIfAbsent(folder.getId());
        folderClosureRepository.linkFromParentAncestors(parent.getId(), folder.getId());
        folderMetricsRepository.incDirectFolder(parent.getId());
        folderMetricsRepository.incDescFolderAncestorsOf(folder.getId());

        FolderObject targetFolder = folder;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storageService.createFolder(targetFolder);
            }
        });

        FolderMetrics metrics = folderMetricsRepository.findById(folder.getId()).orElse(null);
        return FolderDto.from(folder, metrics);
    }

    public FolderDto getRootFolderDto(Member viewer) {
        FolderObject root = getRootFolderOrThrow();

        if (!permissionChecker.canReadFolder(viewer, root)) {
            throw new NotEnoughPermission("FOLDER_READ_DENIED");
        }

        FolderMetrics metrics = folderMetricsRepository.findById(root.getId()).orElse(null);
        return FolderDto.from(root, metrics);
    }

    public FolderDto getFolder(Long folderId, Member viewer) {
        FolderObject folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new FolderNotFoundException("folderId=" + folderId));

        if (!permissionChecker.canReadFolder(viewer, folder)) {
            throw new NotEnoughPermission("FOLDER_READ_DENIED");
        }

        FolderMetrics metrics = folderMetricsRepository.findById(folder.getId()).orElse(null);
        return FolderDto.from(folder, metrics);
    }

    public CursorPageResponse<FolderDto> getChildren(Long folderId, Member viewer, Long cursor, int size) {
        FolderObject parent = folderRepository.findById(folderId)
                .orElseThrow(() -> new FolderNotFoundException("folderId=" + folderId));

        if (!permissionChecker.canReadFolder(viewer, parent)) {
            throw new NotEnoughPermission("FOLDER_READ_DENIED");
        }

        boolean privileged = viewer != null && (viewer.isAdmin() || viewer.isManager());
        CursorResult<FolderDto> result = folderRepository.findChild(parent.getId(), privileged, cursor, size);

        return new CursorPageResponse<>(
                result.items(), result.nextCursor(), result.hasNextCursor(), result.items().size()
        );
    }

    @Transactional
    public void deleteFolder(Long folderId, Member actor) {
        FolderObject folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new FolderNotFoundException("folderId=" + folderId));

        if (!permissionChecker.canDeleteFolder(actor, folder)) {
            throw new NotEnoughPermission("FOLDER_DELETE_DENIED");
        }

        folder.markDeleted();
    }

    @Transactional
    public FolderDto updateFolder(Long folderId, UpdateFolderRequest req, Member actor) {
        FolderObject folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new FolderNotFoundException("folderId=" + folderId));

        if (!permissionChecker.canRenameFolder(actor, folder)) {
            throw new NotEnoughPermission("FOLDER_UPDATE_DENIED");
        }

        if (req.name() != null && !req.name().isBlank()) {
            folder.updateName(req.name());
        }

        if (req.scope() != null) {
            folder.updateScope(req.scope());
        }

        FolderMetrics metrics = folderMetricsRepository.findById(folder.getId()).orElse(null);
        return FolderDto.from(folder, metrics);
    }
}
