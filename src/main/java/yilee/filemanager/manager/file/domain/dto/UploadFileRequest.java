package yilee.filemanager.manager.file.domain.dto;

import jakarta.annotation.Nullable;
import org.springframework.web.multipart.MultipartFile;
import yilee.filemanager.manager.file.domain.enums.FileType;

public record UploadFileRequest(
        @Nullable Long folderId,
        FileType fileType,
        String platform,
        String processName,
        String installPath,
        String commandLine,
        String downloadUrl,
        MultipartFile file
        ) {
}
