package com.healthdiary.repository;

import com.healthdiary.domain.TagType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TagTypeRepository extends JpaRepository<TagType, Long> {

    // 코드 기반으로 조회 (EMOTION, ACTIVITY 등)
    Optional<TagType> findByCode(String code);

    // 이름 기준 오름차순으로 전체 조회
    List<TagType> findAllByOrderByTypeNameAsc();
}