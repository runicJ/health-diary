package com.healthdiary.repository;

import com.healthdiary.domain.DiaryEntry;
import com.healthdiary.domain.Member;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
// 👉 실제 MySQL 연결해서 테스트할 때 사용 (이미 MySQL 연결 테스트 했으니까 이 옵션 유지 추천)
public class DiaryRepositoryTest {

    @Autowired
    private DiaryRepository diaryRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Test
    @DisplayName("수면 기록 저장 후 ID로 조회")
    void save_and_findById() {
        // given
        DiaryEntry entry = DiaryEntry.builder()
                .diaryDate(LocalDate.of(2025, 11, 22))        // diary_date
                .sleepStart(LocalDateTime.of(2025, 11, 21, 23, 30))
                .sleepEnd(LocalDateTime.of(2025, 11, 22, 7, 30))
                .sleepQuality(4)
                .title("테스트 수면 기록")
                .content("테스트 수면 기록 내용")              // memo 역할
                .build();

        DiaryEntry saved = diaryRepository.save(entry);

        // when
        Optional<DiaryEntry> found = diaryRepository.findById(saved.getId());

        // then
        assertThat(found).isPresent();
        assertThat(found.get().getTitle()).isEqualTo("테스트 수면 기록");
        assertThat(found.get().getSleepQuality()).isEqualTo(4);
    }


    @Test
    @DisplayName("여러 건 저장 후 findAll로 전체 조회")
    void findAll_returns_all_entries() {
        // given
        DiaryEntry e1 = DiaryEntry.builder()
                .diaryDate(LocalDate.of(2025, 11, 20))
                .sleepStart(LocalDateTime.of(2025, 11, 19, 23, 0))
                .sleepEnd(LocalDateTime.of(2025, 11, 20, 7, 0))
                .sleepQuality(3)
                .title("첫 번째 기록")
                .content("첫 번째 기록 내용")
                .build();

        DiaryEntry e2 = DiaryEntry.builder()
                .diaryDate(LocalDate.of(2025, 11, 21))
                .sleepStart(LocalDateTime.of(2025, 11, 20, 23, 30))
                .sleepEnd(LocalDateTime.of(2025, 11, 21, 7, 10))
                .sleepQuality(4)
                .title("두 번째 기록")
                .content("두 번째 기록 내용")
                .build();

        diaryRepository.save(e1);
        diaryRepository.save(e2);

        // when
        List<DiaryEntry> all = diaryRepository.findAll();

        // then
        assertThat(all).hasSizeGreaterThanOrEqualTo(2);
        assertThat(all)
                .extracting(DiaryEntry::getTitle)
                .contains("첫 번째 기록", "두 번째 기록");
    }

    @Test
    @DisplayName("기록 수정 - 저장 후 값 변경 반영 여부")
    void update_entry() {
        // given
        DiaryEntry entry = DiaryEntry.builder()
                .diaryDate(LocalDate.of(2025, 11, 22))
                .sleepStart(LocalDateTime.of(2025, 11, 21, 23, 0))
                .sleepEnd(LocalDateTime.of(2025, 11, 22, 7, 0))
                .sleepQuality(2)
                .title("수정 전 제목")
                .content("수정 전 메모")
                .build();

        DiaryEntry saved = diaryRepository.save(entry);

        // when
        saved.setContent("수정 후 메모");
        saved.setSleepQuality(5);
        DiaryEntry updated = diaryRepository.save(saved);

        // then
        assertThat(updated.getContent()).isEqualTo("수정 후 메모");
        assertThat(updated.getSleepQuality()).isEqualTo(5);
    }

    @Test
    @DisplayName("기록 삭제 - delete 후 findById 결과 없음")
    void delete_entry() {
        // given
        DiaryEntry entry = DiaryEntry.builder()
                .diaryDate(LocalDate.of(2025, 11, 22))
                .sleepStart(LocalDateTime.of(2025, 11, 21, 23, 0))
                .sleepEnd(LocalDateTime.of(2025, 11, 22, 7, 0))
                .sleepQuality(1)
                .title("삭제 대상 제목")
                .content("삭제 대상 메모")
                .build();

        DiaryEntry saved = diaryRepository.save(entry);
        Long id = saved.getId();

        // when
        diaryRepository.deleteById(id);

        // then
        Optional<DiaryEntry> deleted = diaryRepository.findById(id);
        assertThat(deleted).isEmpty();
    }

    @Test
    @DisplayName("Member와 함께 DiaryEntry 저장 및 조회")
    void save_with_member_and_find() {
        // given: 멤버 저장
        Member member = Member.builder()
                .email("test@test.com")
                .name("현서")
                .provider("LOCAL")
                .build();

        Member savedMember = memberRepository.save(member);

        // 수면 기록 저장
        DiaryEntry entry = DiaryEntry.builder()
                .member(savedMember)
                .diaryDate(LocalDate.of(2025, 11, 22))
                .title("멤버 연동 테스트")
                .content("연동 성공?")
                .sleepQuality(5)
                .build();

        DiaryEntry savedEntry = diaryRepository.save(entry);

        // when: 조회
        Optional<DiaryEntry> found = diaryRepository.findById(savedEntry.getId());

        // then: 검증
        assertThat(found).isPresent();
        assertThat(found.get().getMember().getEmail()).isEqualTo("test@test.com");
        assertThat(found.get().getMember().getName()).isEqualTo("현서");
    }

    @Test
    void save_diary_with_member() {
        // given: 먼저 멤버 하나 저장
        Member member = Member.builder()
                .email("sleep@healthdiary.com")
                .password("1234")
                .name("수면유저")
                .build();
        member = memberRepository.save(member);

        // 그리고 해당 멤버의 수면 기록 생성
        DiaryEntry diary = DiaryEntry.builder()
                .title("멤버 연관 수면 기록")
                .content("멤버와 함께 저장되는지 테스트")
                .diaryDate(LocalDate.of(2025, 11, 22))
                .sleepStart(LocalDateTime.of(2025, 11, 21, 23, 0))
                .sleepEnd(LocalDateTime.of(2025, 11, 22, 7, 0))
                .sleepQuality(4)
                .member(member) // ⭐ 여기 포인트
                .build();

        // when
        DiaryEntry saved = diaryRepository.save(diary);
        DiaryEntry found = diaryRepository.findById(saved.getId())
                .orElseThrow(() -> new IllegalArgumentException("수면 기록이 없습니다."));

        // then
        assertThat(found.getMember()).isNotNull();
        assertThat(found.getMember().getId()).isEqualTo(member.getId());
        assertThat(found.getMember().getEmail()).isEqualTo("sleep@healthdiary.com");
    }


}
