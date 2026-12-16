package erp.auth.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;

public record LoginResponse(
        String accessToken,
        String name,
        Role role,
        String email,
        @JsonIgnore String refreshToken,
        String employeeNumber,
        TenancyType tenancyType,
        String tenancyCode,
        boolean passwordChangeRequired
) {
    public static LoginResponse from(User user, String accessToken, String refreshToken) {
        return new LoginResponse(
                accessToken,
                user.getName(),
                user.getRole(),
                user.getEmail(),
                refreshToken,
                user.getEmployeeNumber(),
                user.getTenancyType(),
                user.getTenancyCode(),
                user.isPasswordChangeRequired()
        );
    }
}
