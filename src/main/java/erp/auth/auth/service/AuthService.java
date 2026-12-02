package erp.auth.auth.service;


import erp.auth.auth.dto.LoginRequest;
import erp.auth.auth.dto.LoginResponse;
import erp.auth.global.security.JwtProvider;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import erp.auth.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmployeeNumber(request.employeeNumber())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "사번 또는 비밀번호가 일치하지 않습니다."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "사번 또는 비밀번호가 일치하지 않습니다.");
        }

        if (user.getUserStatus() == UserStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "사용자 계정이 정지되었습니다.");
        }

        String accessToken = jwtProvider.createAccessToken(
                user.getName(),
                user.getEmployeeNumber(),
                user.getRole(),
                user.getTenancyType(),
                user.getTenancyCode(),
                user.getUserStatus()
        );

        return LoginResponse.from(user, accessToken);
    }
}

