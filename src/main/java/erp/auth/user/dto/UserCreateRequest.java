package erp.auth.user.dto;

import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserCreateRequest(
        @NotBlank String employeeNumber,
        @NotBlank String name,
        @NotNull Role role,
        @NotNull TenancyType tenancyType,
        @NotBlank String tenancyCode,
        String position,
        @NotBlank String password
        ) {
}
