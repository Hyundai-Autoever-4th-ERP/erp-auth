package erp.auth.user.controller;


import erp.auth.global.response.ApiResponse;
import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.dto.*;
import erp.auth.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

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

    //사용자 목록조회 관리자만 가능
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/users")
    public ApiResponse<Page<UserResponse>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) TenancyType tenancyType,
            @RequestParam(required = false) UserStatus userStatus,
            @ParameterObject
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)Pageable pageable) {
        return ApiResponse.success(userService.getUsers(search, role, tenancyType, userStatus, pageable));

    }

    //사용자 정보수정
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/api/users/{id}")
    public ApiResponse<UserResponse> updateUser(
            @PathVariable Long id,
            @RequestBody UserUpdateRequest request
    ) {
        return ApiResponse.success(userService.updateUser(id, request));
    }

    //내정보수정
    @PatchMapping("/api/users/me")
    public ApiResponse<UserResponse> updateMe(
            Authentication authentication,
            @Valid @RequestBody MyInfoUpdateRequest request
    ) {
        return ApiResponse.success(userService.updateMyInfo(authentication.getName(), request));
    }

    //사용자 상태 변경
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/api/users/{id}/status")
    public ApiResponse<UserResponse> updateStatus(
            @PathVariable Long id,
            @Valid@RequestBody UserStatusUpdateRequest request //추후에 정지사유 같은게 넣을수도있음
    ) {
        return ApiResponse.success(userService.updateStatus(id, request));
    }

    //내정보 조회
    @GetMapping("/api/users/me")
    public ApiResponse<UserResponse> getMe(
            Authentication authentication
    ) {
        return ApiResponse.success(userService.getMyInfo(authentication.getName()));
    }


}
