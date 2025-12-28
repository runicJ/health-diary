package com.healthdiary.domain.common;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * BaseEntity
 * - 모든 엔티티에서 공통으로 쓰는 생성/수정 시간 필드 모음
 * - DB에는 created_at, updated_at 컬럼으로 매핑됨
 */
@Getter
@MappedSuperclass  // @MappedSuperclass = 상속만, 테이블로는 생성되지 않음.  // 이 클래스를 상속한 엔티티에 필드가 같이 매핑되도록 하는 JPA 설정
public abstract class BaseEntity {

    // 최초 저장 시에만 값이 들어가고 이후로는 변경되지 않도록 updatable = false
    @Column(name = "created_at", updatable = false)
    protected LocalDateTime createdAt;

    // 수정될 때마다 갱신되는 시간
    @Column(name = "updated_at")
    protected LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt; // 처음 저장 시 created, updated 동일하게
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();

    }
}