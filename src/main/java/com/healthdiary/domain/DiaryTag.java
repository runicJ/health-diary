package com.healthdiary.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "diary_tag")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class DiaryTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 어떤 일기인지
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "diary_entry_id", nullable = false)
    private DiaryEntry diaryEntry;

    // 어떤 태그인지
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tag_id", nullable = false)
    private Tag tag;

    // 태그가 붙은 시각 (기본값: now)
    @Column(name = "tagged_at", nullable = false)
    private LocalDateTime taggedAt;

    @PrePersist
    protected void onCreate() {
        if (taggedAt == null) {
            taggedAt = LocalDateTime.now();
        }
    }
}