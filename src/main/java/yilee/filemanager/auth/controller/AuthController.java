package yilee.filemanager.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import yilee.filemanager.auth.dto.SignInResponse;
import yilee.filemanager.auth.dto.SignInRequest;
import yilee.filemanager.auth.service.AuthService;
import yilee.filemanager.member.repository.MemberRepository;
import yilee.filemanager.utils.JwtHelper;

import java.util.Date;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/api/v1/sessions")
    public ResponseEntity<SignInResponse> signIn(@Valid @RequestBody SignInRequest request) {
        SignInResponse response = authService.signIn(request);
        return ResponseEntity.ok(response);
    }

}
