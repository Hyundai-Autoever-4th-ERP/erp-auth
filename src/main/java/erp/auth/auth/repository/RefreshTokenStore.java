package erp.auth.auth.repository;


import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RefreshTokenStore {
    private final StringRedisTemplate redisTemplate;
    private static final RedisScript<Long> ROTATE = RedisScript.of(
            "local v = redis.call('GET', KEYS[1]) " +
                    "if v == false then return -1 end " +      // 키 없음(세션 소멸)
                    "if v ~= ARGV[1] then return 0 end " +     // 불일치(경쟁 패/재사용)
                    "redis.call('SET', KEYS[1], ARGV[2], 'PX', ARGV[3]) " +
                    "return 1", Long.class                     // 성공
    );

    //저장
    public void save(Long userId, String tokenHash, Duration ttl) {
        redisTemplate.opsForValue().set("refresh:" + userId, tokenHash, ttl);
    }

    //삭제
    public void delete(Long userId) {
        redisTemplate.delete("refresh:" + userId);
    }

    //검색
    public String find(Long userId) {
        return redisTemplate.opsForValue().get("refresh:" + userId);


    }

    public long rotate(Long userId, String oldHash, String newHash, Duration ttl) {
        Long r = redisTemplate.execute(
                ROTATE,
                List.of("refresh:" + userId),
                oldHash, newHash, String.valueOf(ttl.toMillis())
        );
        return r == null ? 0L : r;   // null이면 안전하게 불일치(0)로 처리
    }
}
