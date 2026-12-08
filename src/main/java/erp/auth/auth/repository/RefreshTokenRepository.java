package erp.auth.auth.repository;

import erp.auth.auth.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    RefreshToken findByUserId(Long userId);

    void deleteByUserId(Long userId);//로그아웃시 리프레시토큰 삭제

    @Modifying//통로가 달라서 변경하는쿼리라고 알려줘야함
    @Query(value = """
        INSERT INTO refresh_token (user_id, token, expires_at)
        VALUES (:userId, :token, :expiresAt)
        ON CONFLICT (user_id)
        DO UPDATE SET token = EXCLUDED.token, expires_at = EXCLUDED.expires_at
        """, nativeQuery = true)
    void upsert(
            @Param("userId") Long userId,
            @Param("token") String token,
            @Param("expiresAt")LocalDateTime expiresAt
            );
}