package yilee.filemanager.manager.file.domain.dto;

import yilee.filemanager.manager.file.domain.entity.FileArtifact;

public record FileArtifactDto(
        Long id,
        String platform,
        String processName,
        String installPath,
        String commandLine,
        String checksumSha256,
        String downloadUrl
) {
    public static FileArtifactDto from(FileArtifact a) {
        if (a == null) return null;
        return new FileArtifactDto(
                a.getId(),
                a.getPlatform(),
                a.getProcessName(),
                a.getInstallPath(),
                a.getCommandLine(),
                a.getChecksumSha256(),
                a.getDownloadUrl()
        );
    }
}