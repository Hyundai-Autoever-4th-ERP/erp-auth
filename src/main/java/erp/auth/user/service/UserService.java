package erp.auth.user.service;

import ch.qos.logback.core.joran.conditional.IfAction;
import erp.auth.auth.repository.AccessBlocklistStore;
import erp.auth.auth.repository.RefreshTokenStore;
import erp.auth.global.error.BusinessException;
import erp.auth.global.error.ErrorCode;
import erp.auth.global.util.TempPasswordGenerator;
import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.dto.*;
import erp.auth.user.repository.UserRepository;
import erp.auth.user.repository.UserSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.boot.data.autoconfigure.web.DataWebProperties;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PutMapping;

import java.time.LocalDateTime;


@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenStore refreshTokenStore;
    private final AccessBlocklistStore accessBlocklistStore;


    //사용자 등록
    public UserCreateResponse register(UserCreateRequest request) {
        //사번 중복 체크
        if (userRepository.existsByEmployeeNumber(request.employeeNumber())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMPLOYEE_NUMBER);
        }

        String tempPassword = TempPasswordGenerator.generate();


        //사용자 생성 빌더로
        User user = User.builder()
                .employeeNumber(request.employeeNumber())
                .name(request.name())
                .passwordHash(passwordEncoder.encode(tempPassword))
                .position(request.position())
                .role(request.role())
                .tenancyType(request.tenancyType())
                .tenancyCode(request.tenancyCode())
                .userStatus(UserStatus.PENDING)
                .mustChangePassword(true)
                .createdAt(LocalDateTime.now())
                .build();

        userRepository.save(user);

        return UserCreateResponse.of(user, tempPassword);
    }

    //비밀번호 변경
    public void changePassword(String employeeNumber, PasswordChangeRequest request) {

        //사번을 검색한다 로그인을 해서 온 사용자임으로 사번은 무조건 있음 검증 완료 그러므로 없다고 뜨면 서버에러를 준다
        User user = userRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR));

        //유저가 정지상태이면 비밀번호 변경을 막는다 만약 허용할경우 비밀번호 변경으로 정지를풀리게
        if (user.getUserStatus() == UserStatus.SUSPENDED) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }

        //새로운 비밀번호와 비밀번호 확인이 같은지 검사한다
        if (!request.newPassword().equals(request.confirmNewPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_CONFIRM_MISMATCH);
        }

        //현재 비번이랑 해시비번이 같은지 확인한다 근데 로그인해서 들어온거면 이걸 굳이 할필요가 있나?
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_PASSWORD);
            //거부 어케하지? 걍 에러코드 던지면 되나?
        }

        //현재비번과 새로운비번이 달라야함
        if (request.newPassword().equals(request.currentPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_SAME_AS_OLD);
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));//해시화

        //조건없이 항상 액티브-> 팬딩일때만 엑티브로
        if (user.getUserStatus() == UserStatus.PENDING) {
            user.setUserStatus(UserStatus.ACTIVE);//펜딩-> 엑티브로
        }
        user.setMustChangePassword(false);
        user.setPasswordChangedAt(LocalDateTime.now());//비밀번호 변경유

        userRepository.save(user);

    }

    //비밀번호 초기화
    @Transactional
    public UserCreateResponse resetPassword(Long id){
        User user = userRepository.findById(id)
                .orElseThrow(()-> new BusinessException(ErrorCode.USER_NOT_FOUND));

        String temp = TempPasswordGenerator.generate();//새로운 비밀번호 생성

        user.setPasswordHash(passwordEncoder.encode(temp));
        user.setMustChangePassword(true);//비밀번호 변경 필요
        userRepository.save(user);

        refreshTokenStore.delete(id);//RT 폐기 → 기존 세션 재발급 차단

        return UserCreateResponse.of(user, temp);


    }

    //유저 상세조회
    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        return UserResponse.of(user);
    }

    //유저 전체조회
    @Transactional(readOnly = true)
    public Page<UserResponse> getUsers(String search, Role role, TenancyType tenancyType, UserStatus userStatus, Pageable pageable) {
        Specification<User> spec = Specification
                .where(UserSpecification.searchLike(search))
                .and(UserSpecification.roleEq(role))
                .and(UserSpecification.tenancyTypeEq(tenancyType))
                .and(UserSpecification.userStatusEq(userStatus));

        return userRepository.findAll(spec, pageable)
                .map(UserResponse::of);
    }

    //유저 정보수정
    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(()-> new BusinessException(ErrorCode.USER_NOT_FOUND));

        //patch이기 때문에 널인것을 확인해야 한다
        //널인지 아닌지를 각각 판단을 해야한다
        if (request.name() != null) user.setName(request.name());
        if (request.position() != null) user.setPosition(request.position());
        if (request.tenancyCode() != null) user.setTenancyCode(request.tenancyCode());
        if (request.tenancyType() != null) user.setTenancyType(request.tenancyType());
        if (request.role() != null) user.setRole(request.role());

        // 패치 적용된 "최종 상태"로 정합성 검증
        validateTenancy(user.getTenancyType(), user.getTenancyCode());
        return UserResponse.of(user);
    }

    //사용자 상태 변경
    @Transactional
    public UserResponse updateStatus(Long id, UserStatusUpdateRequest request) {
        User user = userRepository.findByIdForStatusUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));


        // 명세(p103): 상태 변경은 활성·정지만 허용
        if (request.userStatus() != UserStatus.ACTIVE
                && request.userStatus() != UserStatus.SUSPENDED) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);  // 400
        }
        user.setUserStatus(request.userStatus());

        if (request.userStatus() == UserStatus.SUSPENDED) {
            refreshTokenStore.delete(id);
            accessBlocklistStore.block(user.getEmployeeNumber());
        } else {
            accessBlocklistStore.unblock(user.getEmployeeNumber());
        }

        return UserResponse.of(user);

    }

    //내정보 수정
    @Transactional
    public UserResponse updateMyInfo(String employeeNumber, MyInfoUpdateRequest request) {
        User user = userRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        // 세터로 바꾸면 커밋 시 엔티티 전체가 UPDATE되어, 그 사이 관리자가 바꾼 다른 컬럼(직급 등)을
        // 옛 값으로 덮어쓴다(lost update). 그래서 email 컬럼만 콕 집어 UPDATE 한다.
        if (request.email() != null) {
            userRepository.updateEmail(user.getId(), request.email());
        }

        // 벌크 UPDATE는 영속성 컨텍스트를 우회하므로, 변경 후 다시 조회한 값으로 응답을 만든다.
        User updated = userRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        return UserResponse.of(updated);
    }
    //내정보 조회
    @Transactional(readOnly = true)
    public UserResponse getMyInfo(String employeeNumber) {
        User user = userRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        return UserResponse.of(user);
    }

    private void validateTenancy(TenancyType type, String code) {
        boolean ok = switch (type) {
            case HQ     -> "HQ".equals(code);
            case BRANCH -> code != null && code.matches("WH-BR-[0-9]+");
        };
        if (!ok) throw new BusinessException(ErrorCode.INVALID_INPUT);  // 400
    }
}
