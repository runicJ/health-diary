package com.healthdiary.controller;

import com.healthdiary.domain.Tag;
import com.healthdiary.service.TagService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    @GetMapping("/search")
    public List<TagResponse> search(@RequestParam("q") String keyword) {
        List<Tag> tags = tagService.searchTags(keyword);

        // 엔티티를 그대로 내보내지 말고, 가벼운 DTO로 변환
        return tags.stream()
                .map(tag -> {
                    TagResponse dto = new TagResponse();
                    dto.setId(tag.getId());
                    dto.setName(tag.getName());   // 필드명 맞춰 수정 (tag.getTagName() 등)
                    dto.setEmoji(tag.getEmoji()); // 있으면
                    // dto.setTypeName(tag.getTagType().getName()); 이런 식으로도 가능
                    return dto;
                })
                .toList();
    }

    @Data
    static class TagResponse {
        private Long id;
        private String name;
        private String emoji;
        // 필요하면 typeName, color 등 더 추가 가능
    }
}