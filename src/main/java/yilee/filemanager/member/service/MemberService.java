package yilee.filemanager.member.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import yilee.filemanager.exception.member.CustomMemberException;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.member.domain.dto.SignUpRequest;
import yilee.filemanager.member.domain.dto.SignUpResponse;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.domain.enums.MemberRole;
import yilee.filemanager.member.repository.MemberRepository;
import yilee.filemanager.utils.JwtHelper;

import java.util.Set;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtHelper jwtHelper;

    @Transactional
    public SignUpResponse signUp(SignUpRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new CustomMemberException("DUPLICATED_EMAIL");
        }

        Member member = Member.builder()
                .email(request.email())
                .nickname(request.nickname())
                .password(passwordEncoder.encode(request.password()))
                .memberRoles(Set.of(MemberRole.MANAGER))
                .build();

        Member saved = memberRepository.save(member);

        MemberDto memberDto = new MemberDto(saved.getId(), saved.getEmail(), saved.getNickname(), null, saved.getMemberRoles(), saved.getJoinedAt());

        String accessToken = jwtHelper.generateAccessToken(memberDto);
        String refreshToken = jwtHelper.generateRefreshToken(memberDto);

        return new SignUpResponse(accessToken, refreshToken, memberDto);
    }
}
