package erp.auth.global.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableMethodSecurity// 메소드 단위로 권한 체크 가능
public class SecurityConfig {


    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter, JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint)  {



        //세션사용안함
        http
                .csrf(csrf -> csrf.disable());

        //모든 요청 허용-> 로그인, 리프레시 토큰 요청은 인증없이 허용, 나머지 요청은 인증 필요
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/api/auth/refresh","/actuator/health",//젠킨스
                                "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()//이 Url에 대하여 인증 없음 + 스웨거 관련 URL도 인증 없이 허용
                        .anyRequest().authenticated());
        http
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);//JWT 인증 필터를 UsernamePasswordAuthenticationFilter 전에 추가


        //세션사용안함stateless관리
        http
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS));


        http
                .exceptionHandling(e -> e.authenticationEntryPoint(jwtAuthenticationEntryPoint));//403->401로

        return http.build();
    }
}
