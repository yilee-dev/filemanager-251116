package yilee.filemanager.member.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min=3, max=30) String nickname,
        @NotBlank @Size(min=8, max=64) String password
) {
}
