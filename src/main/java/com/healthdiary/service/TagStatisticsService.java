package com.healthdiary.service;

import com.healthdiary.domain.TagUsageStat;
import com.healthdiary.repository.DiaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagStatisticsService {

    private final DiaryRepository diaryRepository;

    /**
     * 기간 내 TOP 1 태그
     */
    public TagUsageStat getTopTag(LocalDate from, LocalDate to) {
        List<TagUsageStat> list = getTopTags(from, to, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 기간 내 태그 사용 TOP N
     */
    public List<TagUsageStat> getTopTags(LocalDate from, LocalDate to, int limit) {
        Pageable pageable = PageRequest.of(0, limit); // 0페이지, N개
        return diaryRepository.findTagUsageStats(from, to, pageable);
    }
}