package erp.auth.auth;

import erp.auth.auth.controller.AuthController;
import erp.auth.auth.service.AuthService;
import erp.auth.global.error.GlobalExceptionHandler;
import erp.auth.global.security.JwtAuthenticationEntryPoint;
import erp.auth.global.security.JwtAuthenticationFilter;
import erp.auth.global.security.JwtProvider;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * refresh 엔드포인트: RT 쿠키가 없거나(만료·로그아웃) 빈 값이어도
 * 500이 아니라 401(INVALID_TOKEN)로 응답해야 한다. (PR #32 리뷰 반영)
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerRefreshTest {

    @org.springframework.beans.factory.annotation.Autowired
    private MockMvc mvc;

    @MockitoBean private AuthService authService;
    @MockitoBean private JwtProvider jwtProvider;
    @MockitoBean private JwtAuthenticationFilter jwtAuthenticationFilter;
    @MockitoBean private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Test
    @DisplayName("refresh: RT 쿠키가 없으면 500이 아니라 401")
    void refresh_noCookie_returns401() throws Exception {
        mvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("refresh: RT 쿠키가 빈 값이어도 401")
    void refresh_emptyCookie_returns401() throws Exception {
        mvc.perform(post("/api/auth/refresh").cookie(new Cookie("refreshToken", "")))
                .andExpect(status().isUnauthorized());
    }
}
