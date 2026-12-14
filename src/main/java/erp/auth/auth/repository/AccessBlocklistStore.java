package erp.auth.auth.repository;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class AccessBlocklistStore {
    private final StringRedisTemplate redisTemplate;
    private final Duration ttl;
    private final AtomicInteger blockedCount = new AtomicInteger(0);

    public AccessBlocklistStore(
            StringRedisTemplate redisTemplate,
            @Value("${jwt.access-token-expire-time}") long accessTtlMillis
    ) {
        this.redisTemplate = redisTemplate;
        this.ttl = Duration.ofMillis(accessTtlMillis);
    }

    public void block(String employeeNumber) {
        Boolean isNew = redisTemplate.opsForValue()
                .setIfAbsent("blocked:" + employeeNumber, "1", ttl);
        if (Boolean.TRUE.equals(isNew)) blockedCount.incrementAndGet();
    }

    public void unblock(String employeeNumber) {
        Boolean removed = redisTemplate.delete("blocked:" + employeeNumber);
        if (Boolean.TRUE.equals(removed)) blockedCount.decrementAndGet();
    }

    public boolean anyBlocked() {
        return blockedCount.get()>0;
    }

    public boolean isBlocked(String employeeNumber) {
        return Boolean.TRUE.equals(redisTemplate.hasKey("blocked:" + employeeNumber));
    }


}
