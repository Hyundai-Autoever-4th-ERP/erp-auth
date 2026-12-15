package erp.auth.user.repository;

import erp.auth.user.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;


//유저 전체조회에서 쓰기 위해 상속을 늘림
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmployeeNumber(String employeeNumber);
    boolean existsByEmployeeNumber(String employeeNumber);

    // 같은 계정의 정지와 해제가 동시에 들어와도 DB와 Redis에 같은 순서로 반영한다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForStatusUpdate(@Param("id") Long id);

    // 로그인 시각만 콕 집어 갱신한다.
    // last_login_at = (갱신 전) current_login_at, current_login_at = now 를 한 UPDATE로 처리(shift).
    // 엔티티 전체 더티업데이트와 달리 status/password_hash 등 다른 컬럼은 건드리지 않아,
    // 동시에 일어난 관리자 변경(정지/비번초기화)을 덮어쓰지 않는다.
    @Modifying
    @Query("UPDATE User u SET u.lastLoginAt = u.currentLoginAt, u.currentLoginAt = :now WHERE u.id = :id")
    void shiftLoginAt(@Param("id") Long id, @Param("now") LocalDateTime now);

}
