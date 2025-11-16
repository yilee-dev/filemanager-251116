package yilee.filemanager.auth.dto;

import yilee.filemanager.member.domain.dto.MemberDto;

public record SignInResponse(
        String accessToken,
        String refreshToken,
        MemberDto memberDto
) {
}
