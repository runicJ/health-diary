package com.healthdiary.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DiaryEntryForm {

    @NotBlank(message = "제목을 입력해주세요.")
    private String title;

    // 자유 입력 태그 (쉼표로 구분해서 입력: "피곤함, 카페인, 운동후")
    private String tags;

    @NotBlank(message = "내용을 입력해주세요.")
    private String content;

    @NotNull(message = "날짜를 선택해주세요.")
    private String diaryDate;

    private String sleepStart;   // nullable OK
    private String sleepEnd;

    @Min(value = 1, message = "1~5 사이로 입력해주세요.")
    @Max(value = 5, message = "1~5 사이로 입력해주세요.")
    private Integer sleepQuality;

}