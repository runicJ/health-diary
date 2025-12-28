package com.healthdiary.controller;

import com.healthdiary.domain.SleepSummary;
import com.healthdiary.domain.TagUsageStat;
import com.healthdiary.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final StatisticsService statisticsService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {

        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(6);

        // 태그 통계: 최근 7일 최다 태그
        TagUsageStat topTag = statisticsService.getTopTag(from, today);

        // 수면 요약: 최근 7일 수면 요약
        SleepSummary recent7Days = statisticsService.getRecentSleepSummary(7);

        model.addAttribute("pageTitle", "태그 통계 대시보드");
        model.addAttribute("fromDate", from);
        model.addAttribute("toDate", today);

        // 뷰에서 사용할 최다 사용 태그
        model.addAttribute("topTag", topTag);

        // 뷰에서 쓸 수 있도록 추가
        model.addAttribute("sleepSummary7d", recent7Days);

        return "dashboard/index";
    }
}