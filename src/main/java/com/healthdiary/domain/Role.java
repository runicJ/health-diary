package com.healthdiary.domain;

/**
 * WHY: 권한을 문자열로 흩뿌리면 오타/불일치가 생김
 * WHAT: USER/ADMIN 권한을 enum으로 고정해서 안정성 확보
 */
public enum Role {
    USER, ADMIN
}