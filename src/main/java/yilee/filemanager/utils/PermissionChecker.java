package yilee.filemanager.utils;

import org.springframework.stereotype.Component;
import yilee.filemanager.manager.file.domain.entity.FileObject;
import yilee.filemanager.manager.folder.domain.entity.FolderObject;
import yilee.filemanager.manager.folder.domain.enums.FolderScope;
import yilee.filemanager.member.domain.entity.Member;

import java.util.Objects;

@Component
public class PermissionChecker {

    private boolean isPrivileged(Member member) {
        return member != null && member.isPrivileged();
    }

    private boolean isSharedFolder(FolderObject folder) {
        return folder.getScope() == FolderScope.SHARED;
    }

    public boolean canReadFolder(Member member, FolderObject folder) {
        if (folder.isDeleted()) {
            return false;
        }

        if (isPrivileged(member)) {
            return true;
        }

        return isSharedFolder(folder);
    }

    public boolean canCreateFolder(Member member, FolderObject parentFolder) {
        if (parentFolder.isDeleted()) {
            return false;
        }

        return isPrivileged(member);
    }

    public boolean canRenameFolder(Member member, FolderObject folder) {
        if (folder.isDeleted()) {
            return false;
        }

        return isPrivileged(member);
    }

    public boolean canMoveFolder(Member member, FolderObject folder, FolderObject newParent) {
        if (folder.isDeleted() || newParent.isDeleted()) {
            return false;
        }

        if (Objects.equals(folder.getParent(), newParent)) {
            return true;
        }

        return isPrivileged(member);
    }

    public boolean canDeleteFolder(Member member, FolderObject folder) {
        if (folder.isDeleted()) {
            return false;
        }

        return isPrivileged(member);
    }

    public boolean canUploadFile(Member member, FolderObject folder) {
        if (folder.isDeleted()) {
            return false;
        }

        return isPrivileged(member);
    }

    public boolean canDownloadFile(Member member, FileObject file) {
        if (file.isDeleted()) {
            return false;
        }

        FolderObject folder = file.getFolder();

        if (isPrivileged(member)) {
            return true;
        }

        return isSharedFolder(folder);
    }

    public boolean canDeleteFile(Member member, FileObject file) {
        if (file.isDeleted()) {
            return false;
        }

        return isPrivileged(member);
    }

    public boolean canMoveFile(Member member, FileObject file, FolderObject targetFolder) {
        if (file.isDeleted() || targetFolder.isDeleted()) {
            return false;
        }

        return isPrivileged(member);
    }

}
