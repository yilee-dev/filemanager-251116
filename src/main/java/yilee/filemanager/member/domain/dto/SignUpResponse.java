package yilee.filemanager.member.domain.dto;

public record SignUpResponse(
        String accessToken,
        String refreshToken,
        MemberDto memberDto
) {
}
