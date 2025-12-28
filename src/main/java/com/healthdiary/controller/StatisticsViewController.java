package com.healthdiary.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/statistics")
@RequiredArgsConstructor
public class StatisticsViewController {

    /**
     * 태그 사용 통계 페이지 (HTML)
     * templates/admin/statistics/tag-usage.html 로 이동
     */
    @GetMapping("/tag-usage")
    public String tagUsagePage() {
        return "admin/statistics/tag-usage";
    }
}