# 괄호안 쉼표 2.0 (health-diary)

수면 기록을 저장하고, 최근 N일 기준 태그 TOP/수면 요약 통계를 제공하는 Spring Boot 웹 서비스입니다.

## Demo / Repo
- GitHub: https://github.com/runicJ/health-diary

## 주요 기능
- 로그인/로그아웃 (Spring Security)
- `/diary/**`, `/dashboard/**` 로그인 필수 접근 제어
- **내 글만 접근(Owner 정책)**: `id + member.email` 조건 조회로 타인 리소스 접근을 **404로 통일 차단**
- 최근 N일 기준 **태그 TOP**(JPQL 집계 + DTO Projection `TagUsageStat`)
- 최근 N일 기준 **수면 요약**(기록 수 / 평균 수면 시간 / 평균 수면 질)
- **Admin 권한 분리**: `/admin/**`는 `ROLE_ADMIN`만 접근 가능
- 403/404 커스텀 에러 페이지 적용(Whitelabel 비활성화)

## 기술 스택
- Java 17, Spring Boot, Spring Security
- Spring Data JPA, Thymeleaf
- MySQL(Local)

## 로컬 실행 방법
1. MySQL DB 생성: `sleep_diary`
2. `src/main/resources/application.properties` 설정 (DB 계정/비번)
3. 실행: `./gradlew bootRun`
4. 접속: http://localhost:8080

## 참고
- 개발 편의상 CSRF 비활성화/NoOpPasswordEncoder 사용(추후 BCrypt + CSRF 적용 예정)
