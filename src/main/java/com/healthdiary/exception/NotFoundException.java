package com.healthdiary.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * WHY: "내 글만 접근" 정책에서 조회 실패를 항상 404로 통일하기 위함
 * WHAT: 이 예외가 던져지면 Spring이 자동으로 404 상태코드를 세팅한다.
 * HOW: /error -> templates/error/404.html 로 자연스럽게 연결된다.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NotFoundException extends RuntimeException {

    public NotFoundException() {
        super("Not Found");
    }

    public NotFoundException(String message) {
        super(message);
    }
}