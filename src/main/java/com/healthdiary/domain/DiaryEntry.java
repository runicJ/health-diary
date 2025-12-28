package com.healthdiary.domain;

import com.healthdiary.domain.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "diary_entry")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class DiaryEntry extends BaseEntity {

    /**
     * DiaryEntry Entity
     * - 하루 수면 기록 저장
     * - Member와 N:1 관계 예정
     * - 수면 시작/종료 시간, 메모, 수면 질, 태그 연결 예정
     */

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 작성자 (Member) (나중에 회원 기능 붙일 때 쓸 예정)
    // DiaryEntry N : 1 Member
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    // 일기 제목
    @Column(nullable = false)
    private String title;

    // 일기 내용 (긴 글 O)
    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    // 일기 기준 날짜
    @Column(name = "diary_date", nullable = false)
    private LocalDate diaryDate;

    // 📌 잠든 시간 (DB: sleep_start)
    @Column(name = "sleep_start")
    private LocalDateTime sleepStart;

    // 📌 깬 시간 (DB: sleep_end)
    @Column(name = "sleep_end")
    private LocalDateTime sleepEnd;

    // 📌 수면 시간(분 단위) (DB: sleep_duration_min)
    @Column(name = "sleep_duration_min")
    private Integer sleepDurationMin;

    // 📌 수면 질 (1~5) (DB: sleep_quality)
    @Column(name = "sleep_quality")
    private Integer sleepQuality;

    // 📌 알람 시간 (DB: alarm_time)
    @Column(name = "alarm_time")
    private LocalTime alarmTime;

    // 📌 알람 사용 여부 (DB: alarm_enabled)
    @Column(name = "alarm_enabled")
    private Boolean alarmEnabled;

    // 📌 소프트 삭제 플래그 (DB: deleted)
    @Column(name = "deleted")
    private Boolean deleted;

    // DiaryTag 연관관계 (DiaryEntry 1 : N DiaryTag)
    @Builder.Default
    @OneToMany(mappedBy = "diaryEntry", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DiaryTag> diaryTags = new ArrayList<>();

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;

        if (this.deleted == null) this.deleted = false;
        if (this.alarmEnabled == null) this.alarmEnabled = false;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 수면 시간(분)을 "7시간 30분" 같은 문자열로 변환해서 반환
     */
    @Transient
    public String getSleepDurationText() {
        if (sleepDurationMin == null) {
            return "-";
        }

        int total = sleepDurationMin;
        int hours = total / 60;
        int minutes = total % 60;

        if (hours == 0 && minutes == 0) {
            return "-";
        }

        if (hours > 0 && minutes > 0) {
            return hours + "시간 " + minutes + "분";
        } else if (hours > 0) {
            return hours + "시간";
        } else {
            return minutes + "분";
        }
    }

    public void calculateSleepDuration() {
        if (this.sleepStart != null && this.sleepEnd != null) {
            this.sleepDurationMin = (int) java.time.Duration.between(sleepStart, sleepEnd).toMinutes();
        }
    }

    // 연관관계 편의 메서드 (선택)
    public void addDiaryTag(DiaryTag diaryTag) {
        diaryTags.add(diaryTag);
        diaryTag.setDiaryEntry(this);
    }

    public void removeDiaryTag(DiaryTag diaryTag) {
        diaryTags.remove(diaryTag);
        diaryTag.setDiaryEntry(null);
    }

    public void addTag(Tag tag) {
        DiaryTag diaryTag = DiaryTag.builder()
                .diaryEntry(this)
                .tag(tag)
                .build();

        this.diaryTags.add(diaryTag);
    }


    public void clearTags() {
        this.diaryTags.clear();   // orphanRemoval=true면 DiaryTag도 같이 삭제됨
    }
}