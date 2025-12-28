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

/**
 * 태그 기반 통계 계산 서비스
 * - DiaryRepository의 집계 쿼리를 감싸서
 *   컨트롤러에서 쓰기 쉽게 만들어주는 레이어
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final DiaryRepository diaryRepository;

    // =========================
    //  기간별 태그 사용 통계
    // =========================

    /**
     * 기간 내 태그 사용 통계 전체(기본 TOP 50)
     * - 컨트롤러에서 period 계산 후 이 메서드만 호출하면 되도록 래핑
     */
    public List<TagUsageStat> getTagUsageStats(LocalDate from, LocalDate to) {
        int defaultLimit = 50; // 필요하면 20, 100 등으로 바꿔도 됨
        return getTopTags(from, to, defaultLimit);
    }

    /**
     * 기간 내 태그 TOP1 (가장 많이 사용된 태그)
     */
    public TagUsageStat getTopTag(LocalDate from, LocalDate to) {
        List<TagUsageStat> list = getTopTags(from, to, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 기간 내 태그 사용 TOP N 리스트
     */
    public List<TagUsageStat> getTopTags(LocalDate from, LocalDate to, int limit) {
        Pageable pageable = PageRequest.of(0, limit); // 0번 페이지, limit개
        return diaryRepository.findTagUsageStats(from, to, pageable);
    }

    // =========================
    //  수면 질 × 태그 통계
    // =========================

    /**
     * 기간 + 수면 질 범위 기반 태그 TOP N
     */
    public List<TagUsageStat> getTopTagsBySleepQualityRange(
            LocalDate from,
            LocalDate to,
            Integer minQuality,
            Integer maxQuality,
            int limit
    ) {
        Pageable pageable = PageRequest.of(0, limit);
        return diaryRepository.findTagUsageStatsBySleepQuality(from, to, minQuality, maxQuality, pageable);
    }

    /**
     * 좋은 수면(4~5점)에서 자주 등장한 태그 TOP N
     */
    public List<TagUsageStat> getTopTagsForHighQuality(LocalDate from, LocalDate to, int limit) {
        return getTopTagsBySleepQualityRange(from, to, 4, 5, limit);
    }

    /**
     * 나쁜 수면(1~2점)에서 자주 등장한 태그 TOP N
     */
    public List<TagUsageStat> getTopTagsForLowQuality(LocalDate from, LocalDate to, int limit) {
        return getTopTagsBySleepQualityRange(from, to, 1, 2, limit);
    }

    /**
     * 최근 days일 수면 요약
     * - 기록 개수
     * - 평균 수면 시간(시간 단위)
     * - 평균 수면 질
     */
    public SleepSummary getRecentSleepSummary(int days) {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(days - 1);

        var entries = diaryRepository.findByDiaryDateBetween(start, today);

        if (entries.isEmpty()) {
            return new SleepSummary(0L, null, null);
        }

        long count = entries.size();

        // 수면 시간 평균 (분 → 시간)
        double avgMinutes = entries.stream()
                .filter(e -> e.getSleepDurationMin() != null)
                .mapToLong(e -> e.getSleepDurationMin())
                .average()
                .orElse(Double.NaN);

        Double avgHours = Double.isNaN(avgMinutes) ? null : avgMinutes / 60.0;

        // 수면 질 평균
        double avgQuality = entries.stream()
                .filter(e -> e.getSleepQuality() != null)
                .mapToInt(e -> e.getSleepQuality())
                .average()
                .orElse(Double.NaN);

        Double avgQualityBoxed = Double.isNaN(avgQuality) ? null : avgQuality;

        return new SleepSummary(count, avgHours, avgQualityBoxed);
    }
}