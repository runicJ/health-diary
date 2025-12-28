package com.healthdiary.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tag")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 어떤 타입의 태그인지 (감정/활동/환경/증상 등)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tag_type_id", nullable = false)
    private TagType tagType;

    // 태그 이름 (예: '커피', '운동', '야근')
    @Column(nullable = false, unique = true)
    private String name;

    // 태그 색상 (hex 코드 저장 예: #FF8A80)
    @Column(length = 20)
    private String color;

    // 태그 이모지 (예: ☕, 🏃, 😴)
    @Column(length = 10)
    private String emoji;

    // Tag 1 : N DiaryTag
    @Builder.Default
    @OneToMany(mappedBy = "tag")
    private List<DiaryTag> diaryTags = new ArrayList<>();
}