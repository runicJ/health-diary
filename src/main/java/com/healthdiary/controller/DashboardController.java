package com.healthdiary.controller;

import com.healthdiary.domain.SleepSummary;
import com.healthdiary.domain.TagUsageStat;
import com.healthdiary.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final StatisticsService statisticsService;

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {

        // WHY: 대시보드는 "내 데이터"가 전제이므로, 로그인 사용자 식별자(email)가 필요하다.
        // WHAT: Spring Security에서 principal.getName()은 일반적으로 username/email이다.
        String email = principal.getName();

        // 최근 7일 범위 (오늘 포함 7일)
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(6);

        // =========================
        // "내 글 기준" 통계 호출
        // =========================

        // 1) 내 태그 TOP (최근 7일)
        // - list를 받아서 topTag만 뽑는 방식: 화면 확장(Top5 보여주기)도 쉽게 가능
        List<TagUsageStat> topTags7d = statisticsService.getMyTopTags(email, from, today, 10);
        TagUsageStat topTag = topTags7d.isEmpty() ? null : topTags7d.get(0);

        // 2) 내 최근 7일 수면 요약
        SleepSummary recent7Days = statisticsService.getMyRecentSleepSummary(email, 7);

        // =========================
        // Model
        // =========================
        model.addAttribute("pageTitle", "내 대시보드");
        model.addAttribute("fromDate", from);
        model.addAttribute("toDate", today);

        // 뷰에서 사용할 최다 사용 태그
        model.addAttribute("topTag", topTag);

        // (선택) Top10까지 뿌릴 수도 있도록 같이 내려줌
        model.addAttribute("topTags7d", topTags7d);

        // 최근 7일 수면 요약
        model.addAttribute("sleepSummary7d", recent7Days);

        return "dashboard/index";
    }
}