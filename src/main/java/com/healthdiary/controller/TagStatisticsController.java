package com.healthdiary.controller;

import com.healthdiary.domain.TagUsageStat;
import com.healthdiary.service.TagStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/stat")
public class TagStatisticsController {

    private final TagStatisticsService tagStatisticsService;

    @GetMapping("/tags/top")
    public List<TagUsageStat> getTopTags(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return tagStatisticsService.getTopTags(from, to, limit);
    }
}