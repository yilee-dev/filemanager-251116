package yilee.filemanager.manager.file.domain.dto;

import java.util.List;

public record InstallScriptBatchRequest(
        List<Long> fileIds
) {
}
