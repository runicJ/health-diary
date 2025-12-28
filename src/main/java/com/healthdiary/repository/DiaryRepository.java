package com.healthdiary.repository;

import com.healthdiary.domain.DiaryEntry;
import com.healthdiary.domain.Member;
import com.healthdiary.domain.TagUsageStat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface DiaryRepository extends JpaRepository<DiaryEntry, Long> {

    // =========================
    //  다이어리 기본 조회 메서드 (기존)
    // =========================

    // (원래 있던 전역용 메서드들 — 당장은 안 지워도 됨)
    Page<DiaryEntry> findDistinctByDiaryTags_Tag_Name(String tagName, Pageable pageable);

    Page<DiaryEntry> findByTitleContainingIgnoreCaseOrContentContainingIgnoreCase(
            String titleKeyword,
            String contentKeyword,
            Pageable pageable
    );

    // =========================
    //  👇 회원 기준 전용 메서드 추가
    // =========================

    /** 특정 회원의 일기만 조회 */
    Page<DiaryEntry> findByMember(Member member, Pageable pageable);

    /** 특정 회원 + 태그 필터 */
    Page<DiaryEntry> findDistinctByMemberAndDiaryTags_Tag_Name(
            Member member,
            String tagName,
            Pageable pageable
    );

    /** 특정 회원 + 제목/내용 검색 */
    @Query("""
        SELECT d
        FROM DiaryEntry d
        WHERE d.member = :member
          AND (
              LOWER(d.title)   LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR
              LOWER(d.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
        """)
    Page<DiaryEntry> searchByMemberAndKeyword(
            @Param("member") Member member,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // =========================
    //  통계용 쿼리 (그대로 유지)
    // =========================
    @Query("""
    SELECT new com.healthdiary.domain.TagUsageStat(
        t.name,
        t.color,
        t.emoji,
        COUNT(dt)
    )
    FROM DiaryEntry d
    JOIN d.diaryTags dt
    JOIN dt.tag t
    WHERE (:from IS NULL OR d.diaryDate >= :from)
      AND (:to   IS NULL OR d.diaryDate <= :to)
    GROUP BY t.name, t.color, t.emoji
    ORDER BY COUNT(dt) DESC
    """)
    List<TagUsageStat> findTagUsageStats(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            Pageable pageable
    );

    @Query("""
        SELECT new com.healthdiary.domain.TagUsageStat(
            t.name,
            t.color,
            t.emoji,
            COUNT(dt)
        )
        FROM DiaryEntry d
        JOIN d.diaryTags dt
        JOIN dt.tag t
        WHERE (:from IS NULL OR d.diaryDate >= :from)
          AND (:to   IS NULL OR d.diaryDate <= :to)
          AND (:minQ IS NULL OR d.sleepQuality >= :minQ)
          AND (:maxQ IS NULL OR d.sleepQuality <= :maxQ)
        GROUP BY t.name, t.color, t.emoji
        ORDER BY COUNT(dt) DESC
        """)
    List<TagUsageStat> findTagUsageStatsBySleepQuality(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("minQ") Integer minQuality,
            @Param("maxQ") Integer maxQuality,
            Pageable pageable
    );

    List<DiaryEntry> findByDiaryDateBetween(LocalDate start, LocalDate end);

    // 내 이메일 + 기간으로 필터링
    List<DiaryEntry> findByMember_EmailAndDiaryDateBetween(
            String email,
            LocalDate from,
            LocalDate to
    );

    // 내 최근 기록 Top5
    List<DiaryEntry> findTop5ByMember_EmailOrderByDiaryDateDesc(String email);
}