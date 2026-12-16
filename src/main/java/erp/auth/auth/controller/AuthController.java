package erp.auth.auth.controller;

import erp.auth.auth.dto.LoginRequest;
import erp.auth.auth.dto.LoginResponse;
import erp.auth.auth.dto.RefreshResponse;
import erp.auth.auth.service.AuthService;
import erp.auth.global.error.BusinessException;
import erp.auth.global.error.ErrorCode;
import erp.auth.global.response.ApiResponse;
import erp.auth.global.security.JwtProvider;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final JwtProvider jwtProvider;


    //로그인
    @PostMapping("/api/auth/login")
    public ApiResponse<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        LoginResponse result = authService.login(request);
        response.addHeader(HttpHeaders.SET_COOKIE,
                buildRtCookie(result.refreshToken()).toString());
        return ApiResponse.success(result);
    }

    //로그아웃
    @PostMapping("/api/auth/logout")
    public ApiResponse<Void> logout(Authentication authentication,
                                    HttpServletResponse response) {
        authService.logout(authentication.getName());
        response.addHeader(HttpHeaders.SET_COOKIE,
                ResponseCookie.from("refreshToken", "")
                        .httpOnly(true).secure(true).sameSite("Strict")
                        .path("/api/auth/refresh").maxAge(0).build().toString());
        return ApiResponse.success(null);
    }


    //acesstoken재발급
    @PostMapping("/api/auth/refresh")
    public ApiResponse<RefreshResponse> refresh(
            @CookieValue(value = "refreshToken", required = false) String refreshToken,
            HttpServletResponse response
            ) {
        // 쿠키 누락/빈 값(만료·로그아웃 등)도 500이 아니라 401로
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        RefreshResponse result = authService.reissue(refreshToken);
        response.addHeader(HttpHeaders.SET_COOKIE,
                buildRtCookie(result.refreshToken()).toString());
        return ApiResponse.success(result);
    }

    private ResponseCookie buildRtCookie(String rt) {
        return ResponseCookie.from("refreshToken", rt)
                .httpOnly(true)//xss탈취방어
                .secure(true).//Https에서만 전송하도록
                sameSite("Strict")//교차사이트 자동전송 금지->csrf방어
                .path("/api/auth/refresh").
                maxAge(jwtProvider.getRefreshTokenTtl()).//RT TTL과 동일하게(설정값에서 가져옴)
                build();
    }
}
