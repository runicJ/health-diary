package com.healthdiary.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tag_type")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class TagType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 예: EMOTION, ACTIVITY, ENVIRONMENT, SYMPTOM
    @Column(nullable = false, unique = true, length = 50)
    private String code;

    // 예: 감정, 활동, 환경, 증상
    @Column(nullable = false, length = 100)
    private String typeName;

    @Column(length = 255)
    private String description;

    @Column(length = 10)
    private String emoji;

    @Column(name = "default_color", length = 20)
    private String defaultColor;

    // TagType 1 : N Tag
    @Builder.Default
    @OneToMany(mappedBy = "tagType")
    private List<Tag> tags = new ArrayList<>();
}