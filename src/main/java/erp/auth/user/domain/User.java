package erp.auth.user.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

@Entity
@DynamicUpdate   // 실제로 바뀐(dirty) 컬럼만 UPDATE문에 포함 → 동시 수정 시 다른 컬럼 덮어쓰기 방지
@Getter
@Setter
@Table(name = "users")
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String employeeNumber;

    private String email;

    private LocalDateTime lastLoginAt;
    private LocalDateTime passwordChangedAt;
    private LocalDateTime currentLoginAt;

    private String position;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    private TenancyType tenancyType;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private UserStatus userStatus;

    @Column(name = "password_hash")
    private String passwordHash;

    private String tenancyCode;//지점 사용자의 창고 코드

    private LocalDateTime createdAt;

    private boolean mustChangePassword;
    public boolean isPasswordChangeRequired() {
        return userStatus == UserStatus.PENDING || mustChangePassword;
    }




}
