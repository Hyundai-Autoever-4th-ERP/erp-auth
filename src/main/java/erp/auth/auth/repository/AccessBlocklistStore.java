package erp.auth.auth.repository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AccessBlocklistStore {
    private final StringRedisTemplate redisTemplate;
    private final Duration ttl;

    public AccessBlocklistStore(
            StringRedisTemplate redisTemplate,
            @Value("${jwt.access-token-expire-time}") long accessTtlMillis
    ) {
        this.redisTemplate = redisTemplate;
        this.ttl = Duration.ofMillis(accessTtlMillis);
    }

    // 정지된 사용자를 Redis에 등록 (조회·차단은 게이트웨이에서 수행)
    public void block(String employeeNumber) {
        redisTemplate.opsForValue().set("blocked:" + employeeNumber, "1", ttl);
    }

    public void unblock(String employeeNumber) {
        redisTemplate.delete("blocked:" + employeeNumber);
    }
}
