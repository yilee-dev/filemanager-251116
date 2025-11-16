package yilee.filemanager.member.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import yilee.filemanager.member.domain.enums.MemberRole;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter @EqualsAndHashCode(of = "id")
@Builder @NoArgsConstructor @AllArgsConstructor
public class Member {
    @Id @GeneratedValue
    @Column(name = "member_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, unique = true, length = 30)
    private String nickname;

    @Column(nullable = false)
    private String password;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "member_roles",
            joinColumns = @JoinColumn(name = "member_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "member_roles"})
    )
    @Column(name = "member_roles")
    private Set<MemberRole> memberRoles = new HashSet<>();

    @Column(name = "joined_at")
    private LocalDateTime joinedAt;

    public void updateNickname(String nickname) {
        this.nickname = nickname;
    }

    public void updatePassword(String password) {
        this.password = password;
    }

    public void addRole(MemberRole role) {
        this.memberRoles.add(role);
    }

    public boolean hasRole(MemberRole role) {
        return memberRoles != null && memberRoles.contains(role);
    }

    public boolean isAdmin() {
        return hasRole(MemberRole.ADMIN);
    }

    public boolean isManager() {
        return hasRole(MemberRole.MANAGER);
    }

    public boolean isPrivileged() {
        return isAdmin() || isManager();
    }


    @PrePersist
    public void onPersist() {
        this.joinedAt = LocalDateTime.now();
    }

}
