package com.healthdiary.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/**
 * 태그 사용 통계 DTO
 *
 * - DiaryRepository 통계용 JPQL에서 new 로 생성해서 사용하는 전용 DTO
 * - admin 태그 통계 화면(기간별 태그 통계, 수면 질별 태그 통계)에 공통 사용
 *
 * 필드 의미:
 *  tagName : 태그 이름
 *  color   : 태그 색상 (없을 수 있음)
 *  emoji   : 태그 이모지 (없을 수 있음)
 *  count   : 해당 태그가 사용된 총 횟수
 */
@Getter
@AllArgsConstructor
@ToString
public class TagUsageStat {

    private final String tagName;
    private final String color;
    private final String emoji;
    private final long count;
}