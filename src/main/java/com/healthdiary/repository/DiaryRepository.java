package com.healthdiary.repository;

import com.healthdiary.domain.DiaryEntry;
import com.healthdiary.domain.TagUsageStat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiaryRepository extends JpaRepository<DiaryEntry, Long> {

    // =========================
    //  다이어리 기본 조회 메서드
    // =========================

    // (원래 있던 전역용 메서드들 — admin/개발 중 참고용으로 유지 가능)
    Page<DiaryEntry> findDistinctByDiaryTags_Tag_Name(String tagName, Pageable pageable);

    Page<DiaryEntry> findByTitleContainingIgnoreCaseOrContentContainingIgnoreCase(
            String titleKeyword,
            String contentKeyword,
            Pageable pageable
    );

    // =====================================================
    // "내 글만" 조회를 위한 메서드들
    // =====================================================

    /** 내 글 상세/수정/삭제용: id + 내 이메일로만 조회 (없으면 Optional.empty) */
    Optional<DiaryEntry> findByIdAndMember_Email(Long id, String email);

    /** 내 글 목록 (페이지) */
    Page<DiaryEntry> findByMember_Email(String email, Pageable pageable);

    /** 내 글 + 태그 필터 (중복 제거) */
    Page<DiaryEntry> findDistinctByMember_EmailAndDiaryTags_Tag_Name(
            String email,
            String tagName,
            Pageable pageable
    );

    /** 내 글 + 제목/내용 검색 (JPQL로 email 강제) */
    @Query("""
        SELECT d
        FROM DiaryEntry d
        WHERE d.member.email = :email
          AND (
              LOWER(d.title)   LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR
              LOWER(d.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
        """)
    Page<DiaryEntry> searchByEmailAndKeyword(
            @Param("email") String email,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // =====================================================
    // 통계용 쿼리 (admin 전역 통계)
    // =====================================================

    /**
     * WHY: admin 통계 화면에서는 "전체 사용자" 기준의 태그 사용량이 필요할 수 있다.
     * WHAT: 전체 데이터에서 기간(from~to) 기준 태그 사용량 TOP 조회
     */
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

    /**
     * WHY: admin 통계에서 수면질 구간별 태그 통계도 필요할 수 있다.
     * WHAT: 전체 데이터에서 기간 + 수면질 구간으로 태그 사용량 TOP 조회
     */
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

    // =====================================================
    // 대시보드 통계(“내 글 기준”) 전용 쿼리
    // =====================================================

    /**
     * WHY: 대시보드 통계도 "내 글만" 원칙을 지켜야 한다.
     * WHAT: 기간 내 내 일기 개수
     * HOW: member.email + diaryDateBetween
     */
    long countByMember_EmailAndDiaryDateBetween(String email, LocalDate from, LocalDate to);

    /**
     * WHY: 평균은 엔티티를 다 가져오지 말고 DB에서 바로 계산하는 게 효율적이다.
     * WHAT: 기간 내 내 수면질 평균 (null 제외)
     */
    @Query("""
        SELECT COALESCE(AVG(d.sleepQuality), 0)
        FROM DiaryEntry d
        WHERE d.member.email = :email
          AND d.diaryDate BETWEEN :from AND :to
          AND d.sleepQuality IS NOT NULL
        """)
    double avgSleepQualityByEmailAndDateRange(
            @Param("email") String email,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    /**
     * WHY: 수면질 분포(1~5별 count)는 대시보드에서 자주 보여주게 된다.
     * WHAT: 기간 내 내 수면질 분포 (sleepQuality, count)
     * HOW: Object[]로 받고 Service에서 DTO로 변환 (q=Integer, c=Long)
     */
    @Query("""
        SELECT d.sleepQuality, COUNT(d)
        FROM DiaryEntry d
        WHERE d.member.email = :email
          AND d.diaryDate BETWEEN :from AND :to
          AND d.sleepQuality IS NOT NULL
        GROUP BY d.sleepQuality
        ORDER BY d.sleepQuality ASC
        """)
    List<Object[]> findSleepQualityCountsByEmailAndDateRange(
            @Param("email") String email,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    /**
     * WHY: 대시보드 태그 TOP은 "내 기록"을 기준으로 뽑아야 한다.
     * WHAT: 기간 내 내 태그 사용 TOP 조회
     * HOW: 기존 TagUsageStat DTO 그대로 new로 생성 + email 조건 강제
     */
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
        WHERE d.member.email = :email
          AND d.diaryDate BETWEEN :from AND :to
        GROUP BY t.name, t.color, t.emoji
        ORDER BY COUNT(dt) DESC
        """)
    List<TagUsageStat> findMyTagUsageStats(
            @Param("email") String email,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            Pageable pageable
    );

    // =====================================================
    // 기타
    // =====================================================

    // admin/기타 화면에서 기간별 조회에 쓰고 있으면 유지
    List<DiaryEntry> findByDiaryDateBetween(LocalDate start, LocalDate end);

    // 내 이메일 + 기간 엔티티 조회가 필요하면 유지 (하지만 대시보드 통계는 위 집계 쿼리 권장)
    List<DiaryEntry> findByMember_EmailAndDiaryDateBetween(String email, LocalDate from, LocalDate to);

    // 내 최근 기록 Top5
    List<DiaryEntry> findTop5ByMember_EmailOrderByDiaryDateDesc(String email);
}