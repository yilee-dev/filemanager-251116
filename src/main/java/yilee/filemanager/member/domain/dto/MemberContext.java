package yilee.filemanager.member.domain.dto;

import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Data
@Builder @NoArgsConstructor @AllArgsConstructor
public class MemberContext implements UserDetails {
    private Set<GrantedAuthority> authorities;

    private MemberDto memberDto;

    public Map<String, Object> getClaims() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", memberDto.id());
        claims.put("email", memberDto.email());
        claims.put("nickname", memberDto.nickname());
        claims.put("roles", memberDto.memberRoles().stream()
                .map(Enum::name)
                .toList());
        claims.put("joinDate", memberDto.joinedAt().toString());
        return claims;
    }

    @Override
    public String getPassword() {
        return memberDto.password();
    }

    @Override
    public String getUsername() {
        return memberDto.email();
    }
}
