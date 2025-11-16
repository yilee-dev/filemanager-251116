package yilee.filemanager.manager.file.repository;

import yilee.filemanager.manager.file.domain.dto.FileDto;
import yilee.filemanager.manager.file.domain.enums.FileType;
import yilee.filemanager.manager.folder.domain.dto.CursorResult;

public interface FileQueryRepository {
    CursorResult<FileDto> findByFolder(Long folderId, FileType fileType, Long nextCursor, int size);
}
