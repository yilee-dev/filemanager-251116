package yilee.filemanager.manager.folder.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import yilee.filemanager.manager.folder.domain.enums.FolderScope;

public record CreateFolderRequest(
        @NotBlank String name,
        @NotNull Long parentId,
        FolderScope scope
) {
}
