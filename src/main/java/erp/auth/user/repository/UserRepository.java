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

    // 이메일만 콕 집어 갱신한다. shiftLoginAt과 같은 이유로, 엔티티 전체 더티업데이트를 피해
    // 동시에 일어난 관리자 변경(직급/상태 등)을 덮어쓰지 않는다.
    // clearAutomatically = true : 벌크 UPDATE는 영속성 컨텍스트를 우회하므로, 1차 캐시에 남은
    //                             옛 값이 이후 재조회를 가리지 않도록 컨텍스트를 비운다.
    @Modifying(clearAutomatically = true)
    @Query("UPDATE User u SET u.email = :email WHERE u.id = :id")
    void updateEmail(@Param("id") Long id, @Param("email") String email);

}
