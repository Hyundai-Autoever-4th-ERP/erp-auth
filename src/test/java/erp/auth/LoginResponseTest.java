package erp.auth;

import erp.auth.auth.dto.LoginResponse;
import erp.auth.user.domain.Role;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class LoginResponseTest {
    @ParameterizedTest
    @CsvSource({
            "ADMIN, ACTIVE, false, false",
            "ADMIN, ACTIVE, true, true",
            "HQ_STAFF, PENDING, false, true",
            "HQ_STAFF, ACTIVE, false, false"
    })
    void exposesPasswordRequirementUnderBothNames(Role role, UserStatus status,
                                                   boolean flag, boolean expected) {
        var user = User.builder().role(role).userStatus(status).mustChangePassword(flag).build();
        var json = JsonMapper.builder().build().valueToTree(LoginResponse.from(user, "access", "refresh"));

        assertThat(json.required("must_change_password").booleanValue()).isEqualTo(expected);
        assertThat(json.required("passwordChangeRequired").booleanValue()).isEqualTo(expected);
    }
}
