package yilee.filemanager.member.domain.enums;

public enum MemberRole {
    MANAGER, ADMIN;

    public boolean isManagerOrAbove() {
        return this == MANAGER || this == ADMIN;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }
}
