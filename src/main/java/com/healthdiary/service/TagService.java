package com.healthdiary.service;

import com.healthdiary.domain.Tag;
import com.healthdiary.domain.TagType;
import com.healthdiary.repository.TagRepository;
import com.healthdiary.repository.TagTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;
    private final TagTypeRepository tagTypeRepository;

    public List<Tag> findAll() {
        return tagRepository.findAll();
    }

    public Tag findById(Long id) {
        return tagRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 태그입니다. id=" + id));
    }

    @Transactional
    public Tag create(Tag tag, Long typeId) {

        String trimmedName = tag.getName().trim();

        // 중복 체크
        tagRepository.findByNameIgnoreCase(trimmedName)
                .ifPresent(t -> {
                    throw new IllegalArgumentException("이미 존재하는 태그입니다: " + trimmedName);
                });

        TagType type = tagTypeRepository.findById(typeId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 태그 유형입니다. id=" + typeId));

        tag.setName(trimmedName);
        tag.setTagType(type);  // 🔥 여기
        return tagRepository.save(tag);
    }

    @Transactional
    public Tag update(Long id, Tag formTag, Long typeId) {
        Tag tag = findById(id);
        String trimmedName = formTag.getName() != null ? formTag.getName().trim() : "";

        // 본인을 제외한 중복 이름 체크
        tagRepository.findByNameIgnoreCase(trimmedName)
                .filter(t -> !t.getId().equals(id))
                .ifPresent(t -> {
                    throw new IllegalArgumentException("이미 존재하는 태그명입니다: " + trimmedName);
                });

        TagType type = tagTypeRepository.findById(typeId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 태그 유형입니다. id=" + typeId));

        tag.setName(trimmedName);
        tag.setTagType(type);
        tag.setColor(formTag.getColor());
        tag.setEmoji(formTag.getEmoji());

        return tag;
    }

    @Transactional
    public void delete(Long id) {
        tagRepository.deleteById(id);
    }

    /**
     * 태그 자동완성/검색
     * - 키워드가 비어 있으면 빈 리스트 반환
     * - 이름에 키워드가 포함된 상위 10개, 이름 오름차순
     */
    public List<Tag> searchTags(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return List.of(); // Java 9+ (Spring Boot 3는 Java 17이라 OK)
        }

        return tagRepository
                .findTop10ByNameContainingIgnoreCaseOrderByNameAsc(keyword.trim());
    }

    /**
     * "운동, 커피" 같은 문자열을 받아서
     * - 콤마(,) 기준으로 split
     * - trim
     * - 중복 제거
     * - DB에 이미 존재하는 Tag만 조회해서 리스트로 반환
     *
     * ⚠ 아직 없는 태그 이름이 들어오면 예외를 던진다.
     *   (태그 생성은 Admin 화면에서만 하고, 여기서는 기존 태그만 사용한다고 가정)
     */
    public List<Tag> parseAndFindExisting(String tagsText) {
        if (tagsText == null || tagsText.isBlank()) {
            return List.of();
        }

        return Arrays.stream(tagsText.split(","))
                .map(String::trim)               // 앞뒤 공백 제거
                .filter(s -> !s.isEmpty())       // 빈 문자열 제거
                .distinct()                      // 중복 태그명 제거
                .map(name -> tagRepository.findByNameIgnoreCase(name)
                        .orElseThrow(() ->
                                new IllegalArgumentException("존재하지 않는 태그입니다: " + name))
                )
                .collect(Collectors.toList());
    }

}