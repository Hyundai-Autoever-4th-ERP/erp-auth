package erp.auth.auth.dto;

public record LoginRequest(
        String employeeNumber,
        String password
) {
}
