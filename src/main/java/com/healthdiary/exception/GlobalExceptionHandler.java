package com.healthdiary.exception;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * WHY: 기본 에러(Whitelabel) 대신, 우리가 만든 403/404 페이지로 유도해서 UX를 통일한다.
 * WHAT: 예외 타입별로 status code를 설정하고, 스프링부트 /error 처리 흐름으로 보낸다.
 * HOW: res.sendError(404/403)로 상태코드를 세팅하면 templates/error/{code}.html이 렌더링된다.
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public void handleNotFound(NotFoundException e, HttpServletResponse res) throws Exception {
        // 운영에서는 warn 정도가 적당 (로그 폭주 방지)
        log.warn("NotFoundException: {}", e.getMessage());
        res.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public void handleAccessDenied(AccessDeniedException e, HttpServletResponse res) throws Exception {
        log.warn("AccessDeniedException: {}", e.getMessage());
        res.sendError(HttpServletResponse.SC_FORBIDDEN);
    }
}