package erp.auth.user.dto;

import jakarta.validation.constraints.Email;

public record MyInfoUpdateRequest(
        @Email String email
) {
}
