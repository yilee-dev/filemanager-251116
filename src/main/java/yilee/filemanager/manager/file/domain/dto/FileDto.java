package yilee.filemanager.manager.file.domain.dto;


import yilee.filemanager.manager.file.domain.entity.FileObject;
import yilee.filemanager.manager.file.domain.enums.FileType;

import java.time.LocalDateTime;

public record FileDto(
        Long id,
        Long folderId,
        Long ownerId,
        String originalFilename,
        String storeFilename,
        String contentType,
        Long fileSize,
        FileType fileType,
        Integer version,
        LocalDateTime uploadedAt,
        boolean deleted,
        FileArtifactDto artifact
) {
    public static FileDto from(FileObject f) {
        return new FileDto(
                f.getId(),
                f.getFolder().getId(),
                f.getOwnerId(),
                f.getOriginalFilename(),
                f.getStoreFilename(),
                f.getContentType(),
                f.getFileSize(),
                f.getFileType(),
                f.getVersion(),
                f.getUploadedAt(),
                f.isDeleted(),
                FileArtifactDto.from(f.getArtifact())
        );
    }
}
