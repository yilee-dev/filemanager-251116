package yilee.filemanager.security.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import yilee.filemanager.member.domain.dto.MemberContext;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.repository.MemberRepository;
import yilee.filemanager.member.service.MemberService;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final MemberRepository memberRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Member member = memberRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Not Founded User: " + username));

        MemberDto memberDto = new MemberDto(member.getId(), member.getEmail(), member.getNickname(), member.getPassword(), member.getMemberRoles(), member.getJoinedAt());
        Set<GrantedAuthority> authorities = memberDto.memberRoles()
                .stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .collect(Collectors.toSet());

        return MemberContext.builder()
                .memberDto(memberDto)
                .authorities(authorities)
                .build();
    }
}
