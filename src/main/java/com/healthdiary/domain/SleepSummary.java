package com.healthdiary.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SleepSummary {

    /** 요약 대상 일기 개수 */
    private Long entryCount;

    /** 평균 수면 시간 (시간 단위, 예: 7.5면 7시간 30분) */
    private Double avgHours;

    /** 평균 수면 질 (1~5, 소수점 가능) */
    private Double avgQuality;
}