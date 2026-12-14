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
            "if redis.call('GET', KEYS[1]) == ARGV[1] then " +
                    "redis.call('SET', KEYS[1], ARGV[2], 'PX', ARGV[3]) return 1 " +
                    "else return 0 end", Long.class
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

    public boolean rotate(Long userId, String oldHash, String newHash, Duration ttl) {
        Long r = redisTemplate.execute(
                ROTATE,
                List.of("refresh:" + userId),
                oldHash, newHash, String.valueOf(ttl.toMillis())
        );

        return r !=null&&r==1L;
    }
}
