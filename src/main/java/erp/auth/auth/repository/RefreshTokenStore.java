package erp.auth.auth.repository;


import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RefreshTokenStore {
    private final StringRedisTemplate redisTemplate;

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
}
