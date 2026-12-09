package erp.auth.auth.controller;

import erp.auth.auth.dto.LoginRequest;
import erp.auth.auth.dto.LoginResponse;
import erp.auth.auth.dto.RefreshRequest;
import erp.auth.auth.dto.RefreshResponse;
import erp.auth.auth.service.AuthService;
import erp.auth.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;


    //로그인
    @PostMapping("/api/auth/login")
    public ApiResponse<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return ApiResponse.success(authService.login(request));
    }

    //로그아웃
    @PostMapping("/api/auth/logout")
    public ApiResponse<Void> logout(Authentication authentication) {
        authService.logout(authentication.getName());
        return ApiResponse.success(null);
    }


    //acesstoken재발급
    @PostMapping("/api/auth/refresh")
    public ApiResponse<RefreshResponse> refresh(
            @Valid@RequestBody RefreshRequest refreshRequest
            ) {
        return ApiResponse.success(authService.reissue(refreshRequest));
    }
}
