package erp.auth.user.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String employeeNumber;

    private String email;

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
