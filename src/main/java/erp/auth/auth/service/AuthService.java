package erp.auth.auth.service;


import erp.auth.auth.domain.RefreshToken;
import erp.auth.auth.dto.LoginRequest;
import erp.auth.auth.dto.LoginResponse;
import erp.auth.auth.dto.RefreshRequest;
import erp.auth.auth.dto.RefreshResponse;
import erp.auth.auth.repository.RefreshTokenRepository;
import erp.auth.global.error.BusinessException;
import erp.auth.global.error.ErrorCode;
import erp.auth.global.security.JwtProvider;
import erp.auth.global.util.TokenHasher;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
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


        //마지막로그인을 쉬프트 방식으로 구현
        //엔티티 더티체킹(전체행 UPDATE)은 동시 관리자 변경을 옛 스냅샷으로 덮어쓸 수 있어,
        //로그인 시각 두 컬럼만 콕 집어 갱신하는 전용 UPDATE로 처리한다.
        userRepository.shiftLoginAt(user.getId(), LocalDateTime.now());

        String accessToken = jwtProvider.createAccessToken(
                user.getName(),
                user.getEmployeeNumber(),
                user.getRole(),
                user.getTenancyType(),
                user.getTenancyCode(),
                user.getUserStatus(),
                user.isPasswordChangeRequired()
        );
        // RefreshToken 생성
        String refreshToken = jwtProvider.createRefreshToken(
                user.getId()
        );
        LocalDateTime refreshTokenExpiry = jwtProvider.getExpiry(refreshToken);

        String refreshTokenHash = TokenHasher.sha256(refreshToken);



        // RefreshToken 저장(있으면 갱신, 없으면 새로 생성)-> upsert로 구현함
        refreshTokenRepository.upsert(user.getId(), refreshTokenHash, refreshTokenExpiry);

        return LoginResponse.from(user, accessToken, refreshToken);
    }

    //리프레시토큰 재발급
    public RefreshResponse reissue(RefreshRequest request) {
        Claims claims;
        //토큰이 유효한지 확인
        try {
            claims = jwtProvider.getClaims(request.refreshToken());
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        //가져온 토큰이 리프레시인지 확인
        if (!"REFRESH".equals(claims.get("tokenType"))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }


        Long userId = Long.parseLong(claims.getSubject());//파싱해서 유저 아이디 가져옴

        RefreshToken stored = refreshTokenRepository.findByUserId(userId);// 유저아이디로 토큰 가져옴
        if (stored == null) { //유저아이디로 조회했을때 없으면 에러 날림
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        if (!TokenHasher.sha256(request.refreshToken()).equals(stored.getToken())) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        //유저 아이디로 유저 찾아옴
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));

        //만약 유저가 정지 상태이면 리프레시토큰으로 어세스토큰 발급 못하게 막기
        if (user.getUserStatus() == UserStatus.SUSPENDED) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }

        //새로운 어세스토큰 발급
        String newAccessToken = jwtProvider.createAccessToken(
                user.getName(),
                user.getEmployeeNumber(),
                user.getRole(),
                user.getTenancyType(),
                user.getTenancyCode(),
                user.getUserStatus(),
                user.isPasswordChangeRequired()
        );

        //보내줌
        return new RefreshResponse(newAccessToken);



    }

    //로그아웃
    @Transactional
    public void logout(String employeeNumber) {
        User user = userRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR));
        //로그아웃은 인증된 api호출이므로 로그아웃이 안된다면 서버문제라고 판단
        refreshTokenRepository.deleteByUserId(user.getId());

    }
}

