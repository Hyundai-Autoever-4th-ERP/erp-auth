package erp.auth.user.service;

import erp.auth.global.error.BusinessException;
import erp.auth.global.error.ErrorCode;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.dto.UserCreateRequest;
import erp.auth.user.dto.UserCreateResponse;
import erp.auth.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;


@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    public UserCreateResponse register(UserCreateRequest request) {
        //사번 중복 체크
        if (userRepository.existsByEmployeeNumber(request.employeeNumber())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMPLOYEE_NUMBER);
        }

        //사용자 생성 빌더로
        User user = User.builder()
                .employeeNumber(request.employeeNumber())
                .name(request.name())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(request.role())
                .tenancyType(request.tenancyType())
                .tenancyCode(request.tenancyCode())
                .userStatus(UserStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        userRepository.save(user);

        return UserCreateResponse.from(user);
    }

}
