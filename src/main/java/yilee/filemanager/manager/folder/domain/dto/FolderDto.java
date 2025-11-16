package yilee.filemanager.manager.folder.domain.dto;


import yilee.filemanager.manager.folder.domain.entity.FolderMetrics;
import yilee.filemanager.manager.folder.domain.entity.FolderObject;
import yilee.filemanager.manager.folder.domain.enums.FolderScope;

import java.time.LocalDateTime;

public record FolderDto(
        Long id,
        Long parentId,
        Long ownerId,
        String name,
        FolderScope scope,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean deleted,
        long directFileCount,
        long directFolderCount
) {
    public static FolderDto from(FolderObject f, FolderMetrics m) {
        return new FolderDto(
                f.getId(),
                f.getParent() != null ? f.getParent().getId() : null,
                f.getOwnerId(),
                f.getName(),
                f.getScope(),
                f.getCreatedAt(),
                f.getUpdatedAt(),
                f.isDeleted(),
                m != null ? m.getDirectFileCount() : 0L,
                m != null ? m.getDirectFolderCount() : 0L
        );
    }
}