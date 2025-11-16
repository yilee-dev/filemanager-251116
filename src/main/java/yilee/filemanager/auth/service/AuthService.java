package yilee.filemanager.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import yilee.filemanager.auth.dto.SignInRequest;
import yilee.filemanager.auth.dto.SignInResponse;
import yilee.filemanager.member.domain.dto.MemberContext;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.member.repository.MemberRepository;
import yilee.filemanager.utils.JwtHelper;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtHelper jwtHelper;
    private final AuthenticationManager authenticationManager;

    public SignInResponse signIn(SignInRequest request) {
        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(request.email(), request.password());

        Authentication authenticate = authenticationManager.authenticate(authToken);

        MemberContext principal = (MemberContext) authenticate.getPrincipal();
        MemberDto memberDto = principal.getMemberDto();

        MemberDto tokenDto = new MemberDto(memberDto.id(), memberDto.email(), memberDto.nickname(), null, memberDto.memberRoles(), memberDto.joinedAt());
        String accessToken = jwtHelper.generateAccessToken(tokenDto);
        String refreshToken = jwtHelper.generateRefreshToken(tokenDto);

        return new SignInResponse(accessToken, refreshToken, tokenDto);
    }

}
