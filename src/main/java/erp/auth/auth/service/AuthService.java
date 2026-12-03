package erp.auth.auth.service;


import erp.auth.auth.domain.RefreshToken;
import erp.auth.auth.dto.LoginRequest;
import erp.auth.auth.dto.LoginResponse;
import erp.auth.auth.repository.RefreshTokenRepository;
import erp.auth.global.error.BusinessException;
import erp.auth.global.error.ErrorCode;
import erp.auth.global.security.JwtProvider;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;

    // 로그인 처리
    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmployeeNumber(request.employeeNumber())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));//사번이 존재하지 않을 경우 예외 처리

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);//비밀번호가 일치하지 않을 경우 예외 처리
        }

        if (user.getUserStatus() == UserStatus.SUSPENDED) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);//계정 정지 상태일 경우 예외 처리
        }

        String accessToken = jwtProvider.createAccessToken(
                user.getName(),
                user.getEmployeeNumber(),
                user.getRole(),
                user.getTenancyType(),
                user.getTenancyCode(),
                user.getUserStatus()
        );
        // RefreshToken 생성
        String refreshToken = jwtProvider.createRefreshToken(
                user.getId()
        );
        LocalDateTime refreshTokenExpiry = jwtProvider.getExpiry(refreshToken);



        // RefreshToken 저장(있으면 갱신, 없으면 새로 생성)
        RefreshToken existing = refreshTokenRepository.findByUserId(user.getId());
        if (existing != null) {
            existing.updateToken(refreshToken, refreshTokenExpiry);// 기존 토큰이 존재하면 갱신
        } else {
            refreshTokenRepository.save(new RefreshToken(refreshToken, user.getId(), refreshTokenExpiry));
        }

        return LoginResponse.from(user, accessToken, refreshToken);
    }
}

