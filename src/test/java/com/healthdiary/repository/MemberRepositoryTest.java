package com.healthdiary.repository;

import com.healthdiary.domain.Member;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MemberRepositoryTest {

    @Autowired
    private MemberRepository memberRepository;


    @Test
    void save_and_findById() {
        // given
        Member member = Member.builder()
                .email("test@healthdiary.com")
                .password("1234")       // 나중에 인코딩 전까지는 그냥 더미값
                .name("테스트유저")
                .build();

        // when
        Member saved = memberRepository.save(member);
        Optional<Member> foundOpt = memberRepository.findById(saved.getId());

        // then
        assertThat(foundOpt).isPresent();
        Member found = foundOpt.get();
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getEmail()).isEqualTo("test@healthdiary.com");
    }
}