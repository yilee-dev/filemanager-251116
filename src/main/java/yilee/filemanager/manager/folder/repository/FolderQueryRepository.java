package yilee.filemanager.manager.folder.repository;

import yilee.filemanager.manager.folder.domain.dto.CursorResult;
import yilee.filemanager.manager.folder.domain.dto.FolderDto;

public interface FolderQueryRepository {
    CursorResult<FolderDto> findChild(Long parentId, boolean privileged, Long nextCursor, int size);
}
