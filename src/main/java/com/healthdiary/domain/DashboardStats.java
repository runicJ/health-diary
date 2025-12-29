package com.healthdiary.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDate;
import java.util.List;

/**
 * WHY: 대시보드에서 여러 통계(개수/평균/분포/태그Top)를 한 번에 렌더링하므로
 *      Controller/Template이 모델을 여러 개 받지 않도록 "묶음 DTO"를 만든다.
 *
 * WHAT: 기간(start~end) 내 "내 글 기준" 통계 묶음
 *
 * HOW: StatisticsService가 Repository 쿼리 결과를 모아 DashboardStats로 조립해서 반환한다.
 */
@Getter
@AllArgsConstructor
@ToString
public class DashboardStats {

    private final LocalDate startDate;
    private final LocalDate endDate;

    private final long totalEntries;                 // 기간 내 내 일기 수
    private final double avgSleepQuality;            // 기간 내 내 수면질 평균 (null 제외)

    private final List<SleepQualityCount> sleepQualityCounts; // 수면질 분포
    private final List<TagUsageStat> topTags;                 // 태그 Top

    /**
     * 수면질 분포용 DTO
     * - quality: 1~5
     * - count: 해당 수면질로 기록된 일기 수
     */
    @Getter
    @AllArgsConstructor
    @ToString
    public static class SleepQualityCount {
        private final int quality;
        private final long count;
    }
}