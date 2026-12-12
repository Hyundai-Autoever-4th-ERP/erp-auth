package erp.auth.auth.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class LoginAttemptStore {

    private final StringRedisTemplate stringRedisTemplate;
    //최대 5회
    private static final int MAX_FAIL = 5;
    //30분동안 잠금
    private static final Duration LOCK_TTL = Duration.ofMinutes(30);

    private String key(Long userId) {
        return "login:fail:" + userId;
    }

    public long recordFailure(Long userId) {
        Long n = stringRedisTemplate.opsForValue().increment(key(userId));

        stringRedisTemplate.expire(key(userId), LOCK_TTL);

        return n == null ? 0 : n;


    }

    public boolean isLocked(Long userId) {
        String v = stringRedisTemplate.opsForValue().get(key(userId));
        return v != null && Long.parseLong(v) >= MAX_FAIL;
    }

    public void reset(Long userId) {
        stringRedisTemplate.delete(key(userId));
    }


}
