package com.eldercare.backend.administration.account.web.security;

import com.eldercare.backend.administration.account.internal.auth.service.SessionService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Chuỗi lọc của API (002 research A-02): không dùng phiên servlet, form, basic; CSRF thay bằng header
 * {@code X-Requested-From} ở {@link SessionTokenFilter}. Ngoài ba đường của {@link SessionTokenFilter#PUBLIC_PATHS},
 * mọi đường cần phiên; thiếu thì 401 {@code UNAUTHORIZED}.
 */
@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, SessionService sessions, JsonMapper json) throws Exception {
        // Tạo ở đây, không đăng ký bean: bean Filter sẽ bị Spring Boot gắn thêm lần nữa vào chuỗi servlet
        SessionTokenFilter filter = new SessionTokenFilter(sessions, json);
        http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Lượt chuyển sang /error của lỗi chưa xử lý không có phiên: cho qua để giữ mã lỗi thật, không thành
                // 401. Lượt ASYNC (luồng SSE hết hạn hay xong, Tomcat dispatch lại) cũng cho qua: yêu cầu gốc đã được
                // kiểm
                // quyền ở lượt REQUEST, kiểm lại thì AuthorizationDeniedException và ghi stack trace mỗi luồng
                .authorizeHttpRequests(a -> a.dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.ASYNC)
                        .permitAll()
                        .requestMatchers(SessionTokenFilter.PUBLIC_PATHS)
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint((request, response, ex) ->
                        filter.writeProblem(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Cần đăng nhập")))
                .addFilterBefore(filter, AnonymousAuthenticationFilter.class);
        return http.build();
    }
}
