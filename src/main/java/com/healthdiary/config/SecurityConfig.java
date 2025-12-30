package com.healthdiary.config;

import com.healthdiary.domain.Member;
import com.healthdiary.domain.Role;
import com.healthdiary.repository.MemberRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final MemberRepository memberRepository;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                // CSRF는 나중에 다시 켤 수 있음. 지금은 편의상 끔.
                .csrf(csrf -> csrf.disable())

                // 1) URL 접근 권한
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/", "/login", "/css/**", "/js/**", "/images/**",
                                "/h2-console/**"
                        ).permitAll()

                        // 일반 사용자: 로그인만 하면 접근 가능
                        .requestMatchers("/diary/**", "/dashboard/**").authenticated()

                        // 어드민: ADMIN 권한 필요 → 여기서 403 테스트 가능
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        .anyRequest().permitAll()
                )

                // 2) 폼 로그인 설정
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/diary", true)
                        .permitAll()
                )

                // 3) 로그아웃 설정
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )

                // 403 발생 시 예쁜 error/403.html로 보내기
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler((req, res, e) -> res.sendError(HttpServletResponse.SC_FORBIDDEN))
                )

                // (선택) h2-console 프레임 허용
                .headers(headers -> headers.frameOptions(frame -> frame.disable()));

        return http.build();
    }

    // Member 기반 로그인 처리 (email = username)
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            Member member = memberRepository.findByEmail(username)
                    .orElseThrow(() ->
                            new UsernameNotFoundException("사용자를 찾을 수 없습니다: " + username));

            // 핵심: 기존 데이터에 role이 NULL일 수 있으니 기본값 USER로 처리
            Role role = (member.getRole() != null) ? member.getRole() : Role.USER;

            return User.builder()
                    .username(member.getEmail())
                    .password(member.getPassword())
                    // roles()는 내부적으로 ROLE_ prefix를 붙여준다 (USER -> ROLE_USER)
                    .roles(role.name())   // USER or ADMIN
                    .build();
        };
    }

    // 일단 NoOp (평문 비밀번호). 나중에 BCrypt로 바꿀 예정.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return NoOpPasswordEncoder.getInstance();
    }
}