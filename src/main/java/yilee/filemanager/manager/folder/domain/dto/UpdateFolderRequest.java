package yilee.filemanager.manager.folder.domain.dto;

import yilee.filemanager.manager.folder.domain.enums.FolderScope;

public record UpdateFolderRequest(
        String name,
        Long parentId,
        FolderScope scope
) {
}
