package erp.auth.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "사번은 필수 입력 값입니다.") String employeeNumber,
        @NotBlank(message = "비밀번호는 필수 입력 값입니다.") String password
) {
}
