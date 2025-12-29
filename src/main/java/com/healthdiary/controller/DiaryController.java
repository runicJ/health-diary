package com.healthdiary.controller;

import com.healthdiary.domain.DiaryEntry;
import com.healthdiary.domain.DiaryEntryForm;
import com.healthdiary.domain.Member;
import com.healthdiary.domain.Tag;
import com.healthdiary.exception.NotFoundException;
import com.healthdiary.repository.DiaryRepository;
import com.healthdiary.repository.MemberRepository;
import com.healthdiary.service.TagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Controller
public class DiaryController {

    private final DiaryRepository diaryRepository;
    private final MemberRepository memberRepository;
    private final TagService tagService;

    // =====================================================
    // 공통 유틸: 현재 로그인 이메일 가져오기
    // WHY: 컨트롤러 곳곳에서 반복되는 코드 제거
    // WHAT: SecurityContext에서 Authentication 꺼내서 email(username) 반환
    // HOW: auth가 없거나 anonymous면 401
    // =====================================================
    private String getCurrentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // /diary/**는 SecurityConfig에서 로그인 필수로 막지만
        // 혹시 우회/설정 실수 대비해서 안전하게 401 처리
        if (auth == null || auth.getName() == null || "anonymousUser".equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return auth.getName(); // 우리는 username을 email로 쓰는 중
    }

    // =====================================================
    // (핵심) "내 글"만 가져오기: id + email로 조회
    // WHY: 남의 글 id로 URL 때려도 존재 여부를 숨기고 싶다(403 대신 404 추천)
    // WHAT: findByIdAndMember_Email 로 조회
    // HOW: 없으면 NOT_FOUND (404)
    // =====================================================
    private DiaryEntry getMyEntryOr404(Long id) {
        String email = getCurrentEmail();

        // WHY: 남의 글이거나 없는 글이면 존재 여부를 숨기기 위해 404로 통일
        return diaryRepository.findByIdAndMember_Email(id, email)
                .orElseThrow(() -> new NotFoundException("DiaryEntry not found"));
    }
    // =====================================================
    // 목록 (내 글만)
    // =====================================================
    @GetMapping("/diary")
    public String list(
            @RequestParam(value = "tag", required = false) String tag,
            @RequestParam(value = "q", required = false) String keyword,
            @RequestParam(value = "page", defaultValue = "0") int page,
            Model model
    ) {
        String email = getCurrentEmail();

        int pageSize = 10;
        Pageable pageable = PageRequest.of(
                page,
                pageSize,
                Sort.by(Sort.Direction.DESC, "diaryDate")
        );

        Page<DiaryEntry> diaryPage;

        // 분기: 태그 > 검색어 > 전체
        if (tag != null && !tag.isBlank()) {
            diaryPage = diaryRepository
                    .findDistinctByMember_EmailAndDiaryTags_Tag_Name(email, tag, pageable);
            model.addAttribute("activeTag", tag);
            model.addAttribute("activeKeyword", null);

        } else if (keyword != null && !keyword.isBlank()) {
            diaryPage = diaryRepository.searchByEmailAndKeyword(email, keyword, pageable);
            model.addAttribute("activeTag", null);
            model.addAttribute("activeKeyword", keyword);

        } else {
            diaryPage = diaryRepository.findByMember_Email(email, pageable);
            model.addAttribute("activeTag", null);
            model.addAttribute("activeKeyword", null);
        }

        model.addAttribute("sleepRecords", diaryPage.getContent());
        model.addAttribute("page", diaryPage);
        model.addAttribute("activeMenu", "diary");

        // (선택) 템플릿에서 내 이메일이 필요하면 사용
        model.addAttribute("currentEmail", email);

        return "diary/list";
    }

    // =====================================================
    // 새 글 작성 폼
    // =====================================================
    @GetMapping("/diary/new")
    public String form(Model model) {
        model.addAttribute("diaryEntryForm", new DiaryEntryForm());
        model.addAttribute("activeMenu", "diary");
        return "diary/form";
    }

    // =====================================================
    // 저장
    // =====================================================
    @PostMapping("/diary")
    public String save(
            @ModelAttribute("diaryEntryForm") @Valid DiaryEntryForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "diary/form";
        }

        String email = getCurrentEmail();

        // 테스트 계정 생성 로직 제거: 현재 로그인한 멤버로 저장
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("로그인 회원 정보를 찾을 수 없습니다. email=" + email));

        // 날짜/시간 파싱
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

        LocalDateTime start = (form.getSleepStart() != null && !form.getSleepStart().isEmpty())
                ? LocalDateTime.parse(form.getSleepStart(), formatter)
                : null;

        LocalDateTime end = (form.getSleepEnd() != null && !form.getSleepEnd().isEmpty())
                ? LocalDateTime.parse(form.getSleepEnd(), formatter)
                : null;

        Integer durationMin = null;
        if (start != null && end != null) {
            long minutes = Duration.between(start, end).toMinutes();

            // 자정 넘어가는 케이스 보정 (예: 23:00 ~ 07:00)
            if (minutes < 0) minutes += 24 * 60;

            durationMin = (int) minutes;
        }

        DiaryEntry entry = DiaryEntry.builder()
                .member(member)
                .title(form.getTitle())
                .content(form.getContent())
                .diaryDate(LocalDate.parse(form.getDiaryDate()))
                .sleepStart(start)
                .sleepEnd(end)
                .sleepQuality(form.getSleepQuality())
                .sleepDurationMin(durationMin)
                .build();

        // 태그 연결
        List<Tag> tags = tagService.parseAndFindExisting(form.getTags());
        tags.forEach(entry::addTag);

        // (선택) durationMin을 이미 계산했으면 중복이라 나중에 제거 가능
        entry.calculateSleepDuration();

        diaryRepository.save(entry);

        redirectAttributes.addFlashAttribute("successMessage", "수면 기록이 저장되었습니다.");
        return "redirect:/diary";
    }

    // =====================================================
    // 상세 (내 글만)
    // =====================================================
    @GetMapping("/diary/{id}")
    public String detail(@PathVariable Long id, Model model) {
        DiaryEntry entry = getMyEntryOr404(id);

        model.addAttribute("entry", entry);
        model.addAttribute("activeMenu", "diary");
        model.addAttribute("currentEmail", getCurrentEmail()); // (선택)

        return "diary/detail";
    }

    // =====================================================
    // 수정 폼 (내 글만)
    // =====================================================
    @GetMapping("/diary/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        DiaryEntry entry = getMyEntryOr404(id);

        DiaryEntryForm form = new DiaryEntryForm();
        form.setTitle(entry.getTitle());
        form.setContent(entry.getContent());
        form.setDiaryDate(entry.getDiaryDate().toString());

        DateTimeFormatter dtFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
        if (entry.getSleepStart() != null) form.setSleepStart(entry.getSleepStart().format(dtFormatter));
        if (entry.getSleepEnd() != null) form.setSleepEnd(entry.getSleepEnd().format(dtFormatter));
        form.setSleepQuality(entry.getSleepQuality());

        // diaryTags -> "운동, 커피" 문자열로 복원
        String tagsText = entry.getDiaryTags().stream()
                .map(dt -> dt.getTag().getName())
                .collect(Collectors.joining(", "));
        form.setTags(tagsText);

        model.addAttribute("diaryEntryForm", form);
        model.addAttribute("entryId", id);
        model.addAttribute("activeMenu", "diary");

        return "diary/edit";
    }

    // =====================================================
    // 수정 처리 (내 글만)
    // =====================================================
    @PostMapping("/diary/{id}/edit")
    public String update(
            @PathVariable Long id,
            @ModelAttribute("diaryEntryForm") @Valid DiaryEntryForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("entryId", id);
            return "diary/edit";
        }

        DiaryEntry entry = getMyEntryOr404(id);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

        LocalDateTime start = (form.getSleepStart() != null && !form.getSleepStart().isEmpty())
                ? LocalDateTime.parse(form.getSleepStart(), formatter)
                : null;

        LocalDateTime end = (form.getSleepEnd() != null && !form.getSleepEnd().isEmpty())
                ? LocalDateTime.parse(form.getSleepEnd(), formatter)
                : null;

        Integer durationMin = null;
        if (start != null && end != null) {
            long minutes = Duration.between(start, end).toMinutes();
            if (minutes < 0) minutes += 24 * 60;
            durationMin = (int) minutes;
        }

        // 값 반영
        entry.setTitle(form.getTitle());
        entry.setContent(form.getContent());
        entry.setDiaryDate(LocalDate.parse(form.getDiaryDate()));
        entry.setSleepStart(start);
        entry.setSleepEnd(end);
        entry.setSleepQuality(form.getSleepQuality());
        entry.setSleepDurationMin(durationMin);

        // 태그 갱신
        entry.clearTags();
        List<Tag> tags = tagService.parseAndFindExisting(form.getTags());
        tags.forEach(entry::addTag);

        diaryRepository.save(entry);

        redirectAttributes.addFlashAttribute("successMessage", "수면 기록이 수정되었습니다.");
        return "redirect:/diary/" + id;
    }

    // =====================================================
    // 삭제 (내 글만)
    // =====================================================
    @PostMapping("/diary/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        DiaryEntry entry = getMyEntryOr404(id);

        diaryRepository.delete(entry);

        redirectAttributes.addFlashAttribute("successMessage", "수면 기록이 삭제되었습니다.");
        return "redirect:/diary";
    }
}