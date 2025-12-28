package com.healthdiary.config;

import com.healthdiary.domain.Member;
import com.healthdiary.repository.MemberRepository;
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
                        // 정적 리소스, 홈, h2-console 등은 모두 허용
                        .requestMatchers(
                                "/", "/login", "/css/**", "/js/**", "/images/**",
                                "/h2-console/**"
                        ).permitAll()

                        // 일단 /diary, /dashboard, /admin 은 로그인 필요
                        .requestMatchers("/diary/**", "/dashboard/**", "/admin/**")
                        .authenticated()

                        // 나머지는 일단 허용
                        .anyRequest().permitAll()
                )

                // 2) 폼 로그인 설정
                .formLogin(form -> form
                        .loginPage("/login")              // 우리가 만들 login 페이지
                        .loginProcessingUrl("/login")     // POST /login 처리
                        .defaultSuccessUrl("/diary", true) // 로그인 성공하면 /diary로
                        .permitAll()
                )

                // 3) 로그아웃 설정
                .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
        )

                // (선택) h2-console 프레임 허용
                .headers(headers -> headers.frameOptions(frame -> frame.disable()));

        return http.build();
    }

    // Member 기반 로그인 처리 (email = username)
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> { // username 자리에 email이 들어옴
            Member member = memberRepository.findByEmail(username)
                    .orElseThrow(() ->
                            new UsernameNotFoundException("사용자를 찾을 수 없습니다: " + username));

            // 지금은 ROLE_USER 하나만 씀
            return User.builder()
                    .username(member.getEmail())
                    .password(member.getPassword())
                    .roles("USER")
                    .build();
        };
    }

    // 일단 NoOp (평문 비밀번호). 나중에 BCrypt로 바꿀 예정.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return NoOpPasswordEncoder.getInstance();
    }
}