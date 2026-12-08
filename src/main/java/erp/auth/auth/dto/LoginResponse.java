package erp.auth.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.User;

public record LoginResponse(
        String accessToken,
        String name,
        Role role,
        String email,
        String refreshToken,
        String employeeNumber,
        TenancyType tenancyType,
        String tenancyCode,
        @JsonProperty("must_change_password") boolean mustChangePassword
) {
    // 기존 로그인 화면도 동일한 변경 여부를 읽을 수 있도록 유지한다.
    @JsonProperty("passwordChangeRequired")
    public boolean passwordChangeRequired() {
        return mustChangePassword;
    }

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
