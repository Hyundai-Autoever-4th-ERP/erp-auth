package erp.auth.user;

import erp.auth.auth.repository.RefreshTokenStore;
import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.dto.UserStatusUpdateRequest;
import erp.auth.user.repository.UserRepository;
import erp.auth.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "jwt.secret=test-secret-key-for-user-status-change-integration-test-0123456789")
@Transactional
class UserStatusBlocklistTest {
    @Autowired UserService userService;
    @Autowired UserRepository users;
    @Autowired RefreshTokenStore refreshTokens;
    @Autowired StringRedisTemplate redis;
    @Value("${jwt.access-token-expire-time}") long accessTtlMillis;

    private final String employeeNumber = "TEST-" + UUID.randomUUID();
    private final String key = "blocked:" + employeeNumber;
    private Long id;

    @AfterEach
    void cleanUp() {
        redis.delete(key);
        if (id != null) {
            refreshTokens.delete(id);
        }
    }

    @Test
    void 정지하면_사번을_차단하고_해제해도_폐기한_리프레시_토큰은_복구되지_않는다() {
        User user = users.saveAndFlush(User.builder()
                .employeeNumber(employeeNumber).name("상태 변경 테스트")
                .role(Role.HQ_STAFF).tenancyType(TenancyType.HQ).tenancyCode("HQ")
                .createdAt(LocalDateTime.now()).userStatus(UserStatus.ACTIVE)
                .passwordHash("unused").build());
        id = user.getId();
        refreshTokens.save(id, "test-hash", Duration.ofHours(1));

        userService.updateStatus(id, new UserStatusUpdateRequest(UserStatus.SUSPENDED));

        assertThat(refreshTokens.find(id)).isNull();
        assertThat(redis.opsForValue().get(key)).isEqualTo("1");
        assertThat(redis.getExpire(key, TimeUnit.MILLISECONDS))
                .isBetween(accessTtlMillis - 5000, accessTtlMillis);

        userService.updateStatus(id, new UserStatusUpdateRequest(UserStatus.ACTIVE));

        assertThat(redis.hasKey(key)).isFalse();
        assertThat(refreshTokens.find(id)).isNull();
    }
}
