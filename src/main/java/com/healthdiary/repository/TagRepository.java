package com.healthdiary.repository;

import com.healthdiary.domain.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long> {

    /**
     * 태그 이름 일부로 상위 10개 자동완성용 검색
     * - 대소문자 무시
     * - 이름 기준 정렬
     */
    List<Tag> findTop10ByNameContainingIgnoreCaseOrderByNameAsc(String keyword);

    /**
     * 정확한 이름으로 태그 찾기
     * - 저장 시 태그 중복 생성 방지
     */
    Optional<Tag> findByNameIgnoreCase(String name);
}