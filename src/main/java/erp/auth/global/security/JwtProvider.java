package erp.auth.global.security;


import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.UserStatus;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PutMapping;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Component
public class JwtProvider {
    private final SecretKey key;
    private final long accessTokenExpireTime;
    private final long refreshTokenExpireTime;

    //변수 받아주기
    public JwtProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expire-time}") long accessTokenExpireTime,
            @Value("${jwt.refresh-token-expire-time}") long refreshTokenExpireTime
    ) {
        this.key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );
        this.accessTokenExpireTime = accessTokenExpireTime;
        this.refreshTokenExpireTime = refreshTokenExpireTime;
    }

    //어셋토큰 생성
    public String createAccessToken(String name,
                                    String employeeNumber,
                                    Role role,
                                    TenancyType tenancyType,
                                    String tenancyCode,
                                    UserStatus userStatus,
                                    boolean mustChangePassword
                                    ) {
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + accessTokenExpireTime);

        return Jwts.builder()
                .subject(employeeNumber)
                .claim("name", name)
                .claim("role", role)
                .claim("tenancyType", tenancyType)
                .claim("tenancyCode", tenancyCode)
                .claim("userStatus", userStatus)
                .claim("mustChangePassword", mustChangePassword)
                .claim("tokenType", "ACCESS")
                .issuedAt(now)
                .expiration(expireDate)
                .signWith(key)
                .compact();
    }

    //리프레시 토큰 생성
    public String createRefreshToken(Long userId) {
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + refreshTokenExpireTime);

        //유저아이디 를 subject로 설정하고, 토큰 타입을 "REFRESH"로 설정
        return Jwts.builder()
                .subject(userId.toString())
                .claim("tokenType", "REFRESH")
                .issuedAt(now)
                .id(java.util.UUID.randomUUID().toString()) // 고유한 ID 생성 동시에 요청이 들어올때 동일한것이 안나오도록
                .expiration(expireDate)
                .signWith(key)
                .compact();
    }

    //토큰 만료 시간 가져오기
    public LocalDateTime getExpiry(String token) {
        Date exp = getClaims(token).getExpiration();
        return exp.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    //토큰 검증
    public Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // JwtProvider.java 에 추가
    public Duration getRefreshTokenTtl() {
        return Duration.ofMillis(refreshTokenExpireTime);
    }




}
