package yilee.filemanager.member.domain.dto;

import lombok.Getter;
import yilee.filemanager.member.domain.enums.MemberRole;

import java.time.LocalDateTime;
import java.util.Set;

public record MemberDto(
        Long id,
        String email,
        String nickname,
        String password,
        Set<MemberRole> memberRoles,
        LocalDateTime joinedAt
) {
}
