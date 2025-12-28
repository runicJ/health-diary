package com.healthdiary;

import com.healthdiary.domain.Member;
import com.healthdiary.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class MemberRepositoryTest {

    @Autowired
    private MemberRepository memberRepository;

    @Test
    void saveMember() {
        Member member = new Member();
        member.setEmail("test@example.com");
        member.setPassword("1234");
        member.setName("테스터");

        Member saved = memberRepository.save(member);
        System.out.println("저장된 ID = " + saved.getId());
    }
}
