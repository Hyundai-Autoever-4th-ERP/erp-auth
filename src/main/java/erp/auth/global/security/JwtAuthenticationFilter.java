package erp.auth.global.security;

import erp.auth.auth.repository.AccessBlocklistStore;
import erp.auth.global.error.ErrorCode;
import erp.auth.global.response.ApiResponse;
import erp.auth.user.domain.UserStatus;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {



    private final JwtProvider jwtProvider;
    private final ObjectMapper objectMapper;
    private final AccessBlocklistStore accessBlocklistStore;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {



        // 요청 헤더에서 Authorization 헤더를 가져옵니다.
        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String accessToken = authorizationHeader.substring(7);
            try {
                Claims claims = jwtProvider.getClaims(accessToken);
                if ("ACCESS".equals(claims.get("tokenType", String.class))) {
                    String employeeNumber = claims.getSubject();
                    String userStatus = claims.get("userStatus", String.class);

                    if (UserStatus.SUSPENDED.name().equals(userStatus)) {
                        writeError(response, ErrorCode.ACCOUNT_SUSPENDED);
                        return;
                    }
                    // 정지자가 하나라도 있을 때만 Redis 조회
                    if (accessBlocklistStore.anyBlocked()
                            && accessBlocklistStore.isBlocked(employeeNumber)) {
                        writeError(response, ErrorCode.ACCOUNT_SUSPENDED);
                        return;
                    }

                    //비밀번호변경이 트루이면 무조건 비밀번호변경 페이지만 가도록 설정
                    Boolean mustChangePassword = claims.get("mustChangePassword", Boolean.class);
                    if (Boolean.TRUE.equals(mustChangePassword) && !isAllowedForPending(request)) {
                        writeError(response, ErrorCode.PASSWORD_CHANGE_REQUIRED);
                           return;
                    }


                    //팬딩일때 비밀번호변경으로 가도록 설정에서 교체 12/9
//                    if (UserStatus.PENDING.name().equals(userStatus)&&!isAllowedForPending(request)) {
//                        writeError(response, ErrorCode.PASSWORD_CHANGE_REQUIRED);
//                        return;
//                    }


                    String role = claims.get("role", String.class);

                    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
                    var authentication = new UsernamePasswordAuthenticationToken(employeeNumber, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);

    }


    //팬딩일때 접근가능결로 설정
    private boolean isAllowedForPending(HttpServletRequest request) {
        String method = request.getMethod();
        String uri = request.getRequestURI();
        boolean changePassword = "PATCH".equals(method) &&
                "/api/users/me/password".equals(uri);
        boolean logout = "POST".equals(method) && "/api/auth/logout".equals(uri);
        return changePassword || logout;
    }

    private void writeError(HttpServletResponse response, ErrorCode errorCode) throws IOException{
        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        ApiResponse<Void> body = ApiResponse.error(errorCode);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }


}
