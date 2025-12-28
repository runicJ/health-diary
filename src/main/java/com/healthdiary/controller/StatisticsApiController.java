package com.healthdiary.controller;

import com.healthdiary.domain.TagUsageStat;
import com.healthdiary.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/admin/api/statistics")
@RequiredArgsConstructor
public class StatisticsApiController {

    private final StatisticsService statisticsService;

    /**
     * 기간별 태그 사용 통계
     * - period: 7d / 30d / year / all (없으면 30d 기본)
     * - startDate, endDate가 들어오면 period보다 우선
     */
    @GetMapping("/tag-usage")
    public List<TagUsageStat> getTagUsageStats(
            @RequestParam(required = false) String period,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        // 1) 직접 날짜가 들어온 경우 우선
        if (startDate != null || endDate != null) {
            return statisticsService.getTagUsageStats(startDate, endDate);
        }

        // 2) period 기반으로 오늘 기준 날짜 범위 계산
        LocalDate today = LocalDate.now();
        LocalDate computedStart;
        LocalDate computedEnd = today;

        if ("7d".equals(period)) {
            computedStart = today.minusDays(6); // 오늘 포함 7일
        } else if ("30d".equals(period) || period == null) {
            computedStart = today.minusDays(29); // 오늘 포함 30일
        } else if ("year".equals(period)) {
            computedStart = today.withDayOfYear(1); // 올해 1월 1일
        } else if ("all".equals(period)) {
            computedStart = null;  // 전체 기간
            computedEnd = null;
        } else {
            // 알 수 없는 값이면 30일 기본
            computedStart = today.minusDays(29);
        }

        return statisticsService.getTagUsageStats(computedStart, computedEnd);
    }

    /**
     * 수면 질 그룹별 태그 사용 TOP 리스트
     *
     * - group=high : sleepQuality 4~5점 (좋은 수면)
     * - group=low  : sleepQuality 1~2점 (나쁜 수면)
     *
     * - period/startDate/endDate 로 날짜 범위를 정하는 방식은 /tag-usage 와 동일
     */
    @GetMapping("/tag-usage-by-quality")
    public List<TagUsageStat> getTagUsageByQuality(
            @RequestParam String group,
            @RequestParam(required = false) String period,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        LocalDate from;
        LocalDate to;

        // 1) startDate / endDate가 들어온 경우 그대로 사용
        if (startDate != null || endDate != null) {
            from = startDate;
            to = endDate;
        } else {
            // 2) period 기반으로 오늘 기준 날짜 범위 계산 (/tag-usage 로직과 동일)
            LocalDate today = LocalDate.now();
            to = today;

            if ("7d".equals(period)) {
                from = today.minusDays(6);
            } else if ("30d".equals(period) || period == null) {
                from = today.minusDays(29);
            } else if ("year".equals(period)) {
                from = today.withDayOfYear(1);
            } else if ("all".equals(period)) {
                from = null;
                to = null;
            } else {
                from = today.minusDays(29);
            }
        }

        int limit = 5; // 좋은/나쁜 수면 태그 각각 TOP 5

        if ("high".equalsIgnoreCase(group)) {
            // 좋은 수면 (4~5점) 태그 TOP 5
            return statisticsService.getTopTagsForHighQuality(from, to, limit);
        } else if ("low".equalsIgnoreCase(group)) {
            // 나쁜 수면 (1~2점) 태그 TOP 5
            return statisticsService.getTopTagsForLowQuality(from, to, limit);
        } else {
            throw new IllegalArgumentException("지원하지 않는 group 값입니다. (high / low만 허용)");
        }
    }
}