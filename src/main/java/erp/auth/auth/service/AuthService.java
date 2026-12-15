package erp.auth.auth.service;


import erp.auth.auth.dto.LoginRequest;
import erp.auth.auth.dto.LoginResponse;
import erp.auth.auth.dto.RefreshRequest;
import erp.auth.auth.dto.RefreshResponse;
import erp.auth.auth.repository.LoginAttemptStore;
import erp.auth.auth.repository.RefreshTokenStore;
import erp.auth.global.error.BusinessException;
import erp.auth.global.error.ErrorCode;
import erp.auth.global.security.JwtProvider;
import erp.auth.global.util.TokenHasher;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenStore refreshTokenStore;
    private final LoginAttemptStore loginAttemptStore;

    // 로그인 처리
    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmployeeNumber(request.employeeNumber())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));//사번이 존재하지 않을 경우 예외 처리


        //비밀번호 틀림으로인한 계정 잠금 상태인지 확인
        if (loginAttemptStore.isLocked(user.getId())) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }

        //비밀번호가 틀릴경우 카운트시작
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            long fails = loginAttemptStore.recordFailure(user.getId());
            if (fails >= 5) {
                throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
            } else {
                throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);//비밀번호가 일치하지 않을 경우 예외 처리
            }


        }

        if (user.getUserStatus() == UserStatus.SUSPENDED) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);//계정 정지 상태일 경우 예외 처리
        }




        //마지막로그인을 쉬프트 방식으로 구현
        //엔티티 더티체킹(전체행 UPDATE)은 동시 관리자 변경을 옛 스냅샷으로 덮어쓸 수 있어,
        //로그인 시각 두 컬럼만 콕 집어 갱신하는 전용 UPDATE로 처리한다.
        userRepository.shiftLoginAt(user.getId(), LocalDateTime.now());

        //비밀번호 잠금 리셋
        loginAttemptStore.reset(user.getId());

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
        String refreshTokenHash = TokenHasher.sha256(refreshToken);

        //리프레시토큰 레디스에 저장 (TTL 지나면 자동 삭제)
        refreshTokenStore.save(user.getId(), refreshTokenHash, jwtProvider.getRefreshTokenTtl());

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

        //레디스에서 저장된 리프레시 토큰 해시 조회 (없으면 만료/로그아웃/위조)
        String storedHash = refreshTokenStore.find(userId);
        if (storedHash == null) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        //널은 아니지만 해시가 일치하지 않는다? 유효하지만 해시는 다르므로 전에 쓰던것이 탈취당한 것이라고 생각 테이블에서 삭제해준다
        if (!TokenHasher.sha256(request.refreshToken()).equals(storedHash)) {
            refreshTokenStore.delete(userId);
            throw new BusinessException(ErrorCode.TOKEN_REUSE_DETECTED);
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

        //RTR적용 새로운 리프레시토큰 발급
        String newRefreshToken = jwtProvider.createRefreshToken(
                user.getId()
        );
        String newrefreshTokenHash = TokenHasher.sha256(newRefreshToken);

        long rotateResult = refreshTokenStore.rotate(
                userId, storedHash, newrefreshTokenHash, jwtProvider.getRefreshTokenTtl());

        if (rotateResult == -1) {
            // 키 없음: 로그아웃/만료로 세션 소멸
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        } else if (rotateResult == 0) {
            // 동시요청 경쟁에서 진 요청 → 세션(이긴 쪽 RT)은 유지하고 거절만
            // (순차 재사용/탈취는 위 find+해시 비교에서 이미 폐기 처리)
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        // rotateResult == 1 : 성공 → 아래에서 새 토큰 반환

//        refreshTokenStore.save(userId, newrefreshTokenHash, jwtProvider.getRefreshTokenTtl());


        //보내줌
        return new RefreshResponse(newAccessToken, newRefreshToken);



    }

    //로그아웃
    @Transactional
    public void logout(String employeeNumber) {
        User user = userRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR));
        //로그아웃은 인증된 api호출이므로 로그아웃이 안된다면 서버문제라고 판단
        //레디스에서 리프레시 토큰 삭제 -> 재발급 불가
        refreshTokenStore.delete(user.getId());
    }
}

