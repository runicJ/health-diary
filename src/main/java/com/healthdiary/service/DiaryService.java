package com.healthdiary.service;

import com.healthdiary.domain.DiaryEntry;
import com.healthdiary.domain.Tag;
import com.healthdiary.domain.DiaryEntryForm;
import com.healthdiary.repository.DiaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DiaryService {

    private final DiaryRepository diaryRepository;
    private final TagService tagService;

    @Transactional
    public Long createDiary(DiaryEntryForm form) {
        // 1) 기본 DiaryEntry 생성
        DiaryEntry entry = DiaryEntry.builder()
                .title(form.getTitle())
                .content(form.getContent())
                .diaryDate(LocalDate.parse(form.getDiaryDate()))
                .sleepStart(parseDateTimeOrNull(form.getSleepStart()))
                .sleepEnd(parseDateTimeOrNull(form.getSleepEnd()))
                .sleepQuality(form.getSleepQuality())
                .build();

        // 2) 태그 문자열 → Tag 엔티티 리스트로 변환
        List<Tag> tags = tagService.parseAndFindExisting(form.getTags());

        // 3) DiaryEntry에 태그 연결
        tags.forEach(entry::addTag);

        // 4) 저장
        diaryRepository.save(entry);

        return entry.getId();
    }

    private LocalDateTime parseDateTimeOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
        return LocalDateTime.parse(value, formatter);
    }
}