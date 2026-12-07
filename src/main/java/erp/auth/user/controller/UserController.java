package erp.auth.user.controller;


import erp.auth.global.response.ApiResponse;
import erp.auth.user.dto.UserCreateRequest;
import erp.auth.user.dto.UserCreateResponse;
import erp.auth.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;


    @PreAuthorize("hasRole('ADMIN')") // 관리자 권한이 있는 사용자만 접근 가능
    @PostMapping("/api/users")
    public ApiResponse<UserCreateResponse> register(@Valid @RequestBody UserCreateRequest request) {
        return ApiResponse.success(userService.register(request));

    }

}
