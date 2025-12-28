package com.healthdiary.config;

import com.healthdiary.domain.Member;
import com.healthdiary.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner initTestMember() {
        return args -> {
            String email = "test@healthdiary.com";

            memberRepository.findByEmail(email)
                    .orElseGet(() -> {
                        Member m = Member.builder()
                                .email(email)
                                .password(passwordEncoder.encode("1234")) // ← 로그인 비번
                                .name("테스트유저")
                                .isActive(true)
                                .build();
                        return memberRepository.save(m);
                    });
        };
    }
}