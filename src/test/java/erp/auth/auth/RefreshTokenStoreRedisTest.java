package erp.auth.auth;

import erp.auth.auth.repository.RefreshTokenStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 리프레시 토큰이 DB 엔티티 -> Redis 로 이전된 뒤,
 * 실제 Redis에 저장되고 TTL이 걸려 자동 만료 대상이 되는지 검증한다.
 * (로컬 compose redis:16379 / postgres:15431 사용)
 */
@SpringBootTest(properties = {
        "jwt.secret=test-secret-key-for-refresh-token-store-redis-test-0123456789"
})
class RefreshTokenStoreRedisTest {

    private static final Long USER_ID = 999999L;
    private static final String KEY = "refresh:" + USER_ID;

    @Autowired
    private RefreshTokenStore refreshTokenStore;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @AfterEach
    void cleanUp() {
        redisTemplate.delete(KEY);
    }

    @Test
    @DisplayName("save: refresh:{userId} 키에 해시가 저장되고 TTL이 설정된다(자동 만료)")
    void save_storesHashWithTtl() {
        refreshTokenStore.save(USER_ID, "demo-token-hash", Duration.ofDays(14));

        // 값 저장 확인
        assertThat(refreshTokenStore.find(USER_ID)).isEqualTo("demo-token-hash");

        // TTL(초)이 설정됨 -> Redis가 만료 시 자동 삭제 (별도 청소 배치 불필요)
        Long ttlSeconds = redisTemplate.getExpire(KEY);
        System.out.println("[EVIDENCE] key=" + KEY + " value=" + refreshTokenStore.find(USER_ID)
                + " ttl(sec)=" + ttlSeconds);
        assertThat(ttlSeconds).isGreaterThan(Duration.ofDays(13).toSeconds());
    }

    @Test
    @DisplayName("delete: 로그아웃 시 키가 삭제되고 find는 null을 반환한다")
    void delete_removesKey() {
        refreshTokenStore.save(USER_ID, "demo-token-hash", Duration.ofDays(14));

        refreshTokenStore.delete(USER_ID);

        assertThat(refreshTokenStore.find(USER_ID)).isNull();
    }

    @Test
    @DisplayName("rotate: 동시 경쟁에서 진 요청(0)은 이긴 요청의 RT를 지우지 않는다")
    void rotate_concurrentLoser_keepsWinnerSession() {
        // given: 두 요청이 같은 현재 RT(oldHash)로 동시에 들어온 상황
        String oldHash = "hash-0";
        String winnerHash = "hash-1";
        String loserHash = "hash-2";
        refreshTokenStore.save(USER_ID, oldHash, Duration.ofDays(14));

        // when: 한쪽은 CAS 성공(회전), 다른 쪽은 이미 값이 바뀌어 CAS 실패
        long winner = refreshTokenStore.rotate(USER_ID, oldHash, winnerHash, Duration.ofDays(14));
        long loser = refreshTokenStore.rotate(USER_ID, oldHash, loserHash, Duration.ofDays(14));

        // then: 이긴 쪽 1 / 진 쪽 0, 그리고 세션(이긴 쪽 RT)은 삭제되지 않고 유지
        assertThat(winner).isEqualTo(1L);
        assertThat(loser).isEqualTo(0L);
        assertThat(refreshTokenStore.find(USER_ID)).isEqualTo(winnerHash);
        System.out.println("[EVIDENCE] winner=" + winner + " loser=" + loser
                + " stored=" + refreshTokenStore.find(USER_ID));
    }

    @Test
    @DisplayName("rotate: 저장된 RT가 없으면 -1(세션 소멸)을 반환한다")
    void rotate_keyGone_returnsMinusOne() {
        // given: 로그아웃/만료로 키 없음
        refreshTokenStore.delete(USER_ID);

        // when
        long result = refreshTokenStore.rotate(USER_ID, "any-old", "any-new", Duration.ofDays(14));

        // then
        assertThat(result).isEqualTo(-1L);
    }
}
