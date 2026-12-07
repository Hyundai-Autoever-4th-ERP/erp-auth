package erp.auth.user.dto;

import erp.auth.user.domain.Role;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;

import java.time.LocalDateTime;

public record UserCreateResponse(
    Long id,
    String employeeNumber,
    String name,
    Role role,
    UserStatus userStatus){
    public static UserCreateResponse from(User user) {
        return new UserCreateResponse(
                user.getId(),
                user.getEmployeeNumber(),
                user.getName(),
                user.getRole(),
                user.getUserStatus()
        );
    }
}
