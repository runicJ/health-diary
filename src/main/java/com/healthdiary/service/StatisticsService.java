package com.healthdiary.service;

import com.healthdiary.domain.SleepSummary;
import com.healthdiary.domain.TagUsageStat;
import com.healthdiary.repository.DiaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final DiaryRepository diaryRepository;

    // =====================================================
    // [ADMIN / 전역 통계] - 기존 유지 (필요한 화면에서만 사용)
    // =====================================================

    public List<TagUsageStat> getTagUsageStats(LocalDate from, LocalDate to) {
        int defaultLimit = 50;
        return getTopTags(from, to, defaultLimit);
    }

    public TagUsageStat getTopTag(LocalDate from, LocalDate to) {
        List<TagUsageStat> list = getTopTags(from, to, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<TagUsageStat> getTopTags(LocalDate from, LocalDate to, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return diaryRepository.findTagUsageStats(from, to, pageable); // 전역
    }

    public List<TagUsageStat> getTopTagsBySleepQualityRange(
            LocalDate from,
            LocalDate to,
            Integer minQuality,
            Integer maxQuality,
            int limit
    ) {
        Pageable pageable = PageRequest.of(0, limit);
        return diaryRepository.findTagUsageStatsBySleepQuality(from, to, minQuality, maxQuality, pageable); // 전역
    }

    public List<TagUsageStat> getTopTagsForHighQuality(LocalDate from, LocalDate to, int limit) {
        return getTopTagsBySleepQualityRange(from, to, 4, 5, limit);
    }

    public List<TagUsageStat> getTopTagsForLowQuality(LocalDate from, LocalDate to, int limit) {
        return getTopTagsBySleepQualityRange(from, to, 1, 2, limit);
    }

    // =====================================================
    // [DASHBOARD / 내 글 기준] - 새로 추가 (email 필수)
    // =====================================================

    /**
     * WHY: 대시보드 통계는 "내 글만"이 원칙이므로 email을 파라미터로 강제한다.
     * WHAT: 기간 내 내 태그 TOP N
     * HOW: Repository에서 member.email 조건이 들어간 findMyTagUsageStats를 사용한다.
     */
    public List<TagUsageStat> getMyTopTags(String email, LocalDate from, LocalDate to, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return diaryRepository.findMyTagUsageStats(email, from, to, pageable);
    }

    /**
     * 최근 days일 "내 기록" 수면 요약
     * - 기록 개수
     * - 평균 수면 시간(시간)
     * - 평균 수면 질
     *
     * WHY: 기존 findByDiaryDateBetween은 전체 사용자 데이터를 섞어서 위험했다.
     * HOW: findByMember_EmailAndDiaryDateBetween 로 email 필터를 강제한다.
     */
    public SleepSummary getMyRecentSleepSummary(String email, int days) {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(days - 1L);

        var entries = diaryRepository.findByMember_EmailAndDiaryDateBetween(email, start, today);

        if (entries.isEmpty()) {
            return new SleepSummary(0L, null, null);
        }

        long count = entries.size();

        // 평균 수면 시간(분 → 시간)
        double avgMinutes = entries.stream()
                .filter(e -> e.getSleepDurationMin() != null)
                .mapToLong(e -> e.getSleepDurationMin())
                .average()
                .orElse(Double.NaN);

        Double avgHours = Double.isNaN(avgMinutes) ? null : avgMinutes / 60.0;

        // 평균 수면 질
        double avgQuality = entries.stream()
                .filter(e -> e.getSleepQuality() != null)
                .mapToInt(e -> e.getSleepQuality())
                .average()
                .orElse(Double.NaN);

        Double avgQualityBoxed = Double.isNaN(avgQuality) ? null : avgQuality;

        return new SleepSummary(count, avgHours, avgQualityBoxed);
    }
}