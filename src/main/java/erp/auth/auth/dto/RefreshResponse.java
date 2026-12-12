package erp.auth.auth.dto;

public record RefreshResponse(
        String accessToken,
        String refreshToken
) {
}
