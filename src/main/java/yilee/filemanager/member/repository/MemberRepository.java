package yilee.filemanager.member.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import yilee.filemanager.member.domain.entity.Member;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long>, MemberQueryRepository {
    Optional<Member> findByEmail(String username);

    boolean existsByEmail(String email);
}
