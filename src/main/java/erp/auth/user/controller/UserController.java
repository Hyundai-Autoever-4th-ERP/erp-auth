package erp.auth.user.controller;


import erp.auth.global.response.ApiResponse;
import erp.auth.user.dto.PasswordChangeRequest;
import erp.auth.user.dto.UserCreateRequest;
import erp.auth.user.dto.UserCreateResponse;
import erp.auth.user.dto.UserResponse;
import erp.auth.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;


    @PreAuthorize("hasRole('ADMIN')") // 관리자 권한이 있는 사용자만 접근 가능
    @PostMapping("/api/users")
    public ApiResponse<UserCreateResponse> register(@Valid @RequestBody UserCreateRequest request) {
        return ApiResponse.success(userService.register(request));

    }

    //비밀번호 변경
    @PatchMapping("/api/users/me/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request, Authentication authentication) {
        userService.changePassword(authentication.getName(), request);
        return ApiResponse.success(null);//성공이라고 해줘야하나?
    }


    //비밀번호 초기화 관리자만 가능
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/users/{id}/password/reset")
    public ApiResponse<UserCreateResponse> resetPassword(@PathVariable Long id) {
        return ApiResponse.success(userService.resetPassword(id));

    }

    //사용자 상세조회 관리자만 가능
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/users/{id}")
    public ApiResponse<UserResponse> getUser(@PathVariable Long id) {
        return ApiResponse.success(userService.getUser(id));
    }

}
