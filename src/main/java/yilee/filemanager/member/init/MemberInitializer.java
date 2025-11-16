package yilee.filemanager.member.init;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.domain.enums.MemberRole;
import yilee.filemanager.member.repository.MemberRepository;

import java.util.EnumSet;

@Component
@RequiredArgsConstructor
public class MemberInitializer implements ApplicationRunner {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        Member root = memberRepository.findByEmail("youngin.lee@donghee.co.kr").orElseGet(() -> {
            Member m = Member.builder()
                    .email("youngin.lee@donghee.co.kr")
                    .password(passwordEncoder.encode("DHD@ngh222"))
                    .nickname("root")
                    .memberRoles(EnumSet.of(MemberRole.MANAGER, MemberRole.ADMIN))
                    .build();
            return memberRepository.save(m);
        });
    }
}
