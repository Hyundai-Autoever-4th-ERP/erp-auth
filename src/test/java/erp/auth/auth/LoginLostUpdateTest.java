package erp.auth.auth;

import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 로그인 시 '마지막 로그인 시각' 저장이 동시 관리자 변경(계정 상태/비밀번호)을
 * 옛 스냅샷으로 덮어쓰는(lost update) 문제를 '결정적으로' 재현한다.
 *
 * 재현 방식(경합 sleep 없이 확정적):
 *   1) 로그인 트랜잭션이 user 로드 (스냅샷 status=ACTIVE)
 *   2) 그 '중간'에 관리자 트랜잭션(REQUIRES_NEW)이 status=SUSPENDED 로 커밋
 *   3) 로그인 트랜잭션이 로그인 시각을 세팅하고 커밋 → Hibernate 더티체킹이
 *      '엔티티 전체 컬럼'을 UPDATE (status=ACTIVE 옛값 포함) → SUSPENDED 덮어씀
 */
@SpringBootTest(properties = {
        "jwt.secret=test-secret-key-for-login-lost-update-concurrency-test-0123456789",
        "spring.jpa.show-sql=true",
        "spring.jpa.properties.hibernate.format_sql=true",
        "logging.level.org.hibernate.SQL=DEBUG"
})
class LoginLostUpdateTest {

    private static final String EMP = "LOSTUPD_TEST";

    @Autowired UserRepository userRepository;
    @Autowired PlatformTransactionManager txManager;
    @Autowired JdbcTemplate jdbc;

    private Long userId;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM users WHERE employee_number = ?", EMP);
        jdbc.update("""
                INSERT INTO users
                  (employee_number, name, role, tenancy_type, tenancy_code,
                   status, created_at, password_hash, must_change_password)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                EMP, "동시성테스트", "HQ_STAFF", "HQ", "HQ",
                "ACTIVE", Timestamp.valueOf(LocalDateTime.now()), "dummy-hash", false);
        userId = jdbc.queryForObject(
                "SELECT id FROM users WHERE employee_number = ?", Long.class, EMP);
    }

    @AfterEach
    void tearDown() {
        jdbc.update("DELETE FROM users WHERE employee_number = ?", EMP);
    }

    @Test
    void 로그인_시각저장이_동시_관리자_상태변경을_덮어쓰지_않는다() {
        TransactionTemplate login = new TransactionTemplate(txManager);
        TransactionTemplate adminTx = new TransactionTemplate(txManager);
        adminTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        login.executeWithoutResult(s -> {
            // 1) 로그인 트랜잭션: user 로드 (스냅샷 ACTIVE)
            User user = userRepository.findById(userId).orElseThrow();

            // 2) 중간에 관리자(별도 트랜잭션)가 '정지'로 변경 후 커밋
            adminTx.executeWithoutResult(s2 -> {
                User admin = userRepository.findById(userId).orElseThrow();
                admin.setUserStatus(UserStatus.SUSPENDED);
                userRepository.saveAndFlush(admin);
            });

            // 3) 로그인의 영속화 단계 — 수정 방식(로그인 시각 2컬럼만 타깃 UPDATE)
            userRepository.shiftLoginAt(userId, LocalDateTime.now());
            // status/password_hash 는 UPDATE문에 없어 동시 관리자 변경을 덮어쓰지 않음
        });

        String status = jdbc.queryForObject(
                "SELECT status FROM users WHERE id = ?", String.class, userId);

        // 기대: 관리자가 바꾼 SUSPENDED 가 보존되어야 한다
        // 현재(버그): 로그인이 전체행을 덮어써서 ACTIVE 로 되돌아감 → 아래 단언 실패(RED)
        assertThat(status).isEqualTo("SUSPENDED");
    }
}
