package erp.auth.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record MyInfoUpdateRequest(
        @Email @Size(max = 40)String email
) {
}
