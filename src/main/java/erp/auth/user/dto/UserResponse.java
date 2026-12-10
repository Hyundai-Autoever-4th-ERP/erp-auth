package erp.auth.user.dto;

import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String employeeNumber,
        String name,
        String position,
        Role role,
        TenancyType tenancyType,
        String tenancyCode,
        UserStatus userStatus,
        LocalDateTime createdAt,
        LocalDateTime passwordChangedAt,
        LocalDateTime lastLoginAt,
        String email
) {
    public static UserResponse of(User user) {
       return new UserResponse(
               user.getId(),
               user.getEmployeeNumber(),
               user.getName(),
               user.getPosition(),
               user.getRole(),
               user.getTenancyType(),
               user.getTenancyCode(),
               user.getUserStatus(),
               user.getCreatedAt(),
               user.getPasswordChangedAt(),
               user.getLastLoginAt(),
               user.getEmail()
       );

    }
}
