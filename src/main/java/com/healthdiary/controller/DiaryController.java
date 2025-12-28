// TODO: detail/edit/delete도 로그인한 사용자 자신의 글만 조회/수정/삭제 가능하도록 검증 추가하기

package com.healthdiary.controller;

import com.healthdiary.domain.DiaryEntry;
import com.healthdiary.domain.DiaryEntryForm;
import com.healthdiary.domain.Member;
import com.healthdiary.repository.DiaryRepository;
import com.healthdiary.repository.MemberRepository;
import com.healthdiary.service.TagService;
import com.healthdiary.domain.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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

    @GetMapping("/diary")
    public String list(
            @RequestParam(value = "tag", required = false) String tag,
            @RequestParam(value = "q", required = false) String keyword,
            @RequestParam(value = "page", defaultValue = "0") int page,
            Model model
    ) {
        int pageSize = 10;
        Pageable pageable = PageRequest.of(
                page,
                pageSize,
                Sort.by(Sort.Direction.DESC, "diaryDate")
        );

        // 🔒 1) 현재 로그인한 사용자 정보 가져오기
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();

        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("로그인 회원을 찾을 수 없습니다. email=" + email));

        Page<DiaryEntry> diaryPage;

        // 🔍 2) 태그/검색/전체 — 항상 'member' 기준으로 조회
        if (tag != null && !tag.isBlank()) {
            diaryPage = diaryRepository.findDistinctByMemberAndDiaryTags_Tag_Name(member, tag, pageable);
            model.addAttribute("activeTag", tag);
            model.addAttribute("activeKeyword", null);
        } else if (keyword != null && !keyword.isBlank()) {
            diaryPage = diaryRepository.searchByMemberAndKeyword(member, keyword, pageable);
            model.addAttribute("activeTag", null);
            model.addAttribute("activeKeyword", keyword);
        } else {
            diaryPage = diaryRepository.findByMember(member, pageable);
            model.addAttribute("activeTag", null);
            model.addAttribute("activeKeyword", null);
        }

        model.addAttribute("sleepRecords", diaryPage.getContent());
        model.addAttribute("page", diaryPage);
        model.addAttribute("activeMenu", "diary");

        return "diary/list";
    }

    @GetMapping("/diary/new")
    public String form(Model model) {
        model.addAttribute("diaryEntryForm", new DiaryEntryForm());
        model.addAttribute("activeMenu", "diary");
        // new.html 사용
        return "diary/form";
    }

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

        // 1) 현재 로그인한 사용자 이메일 가져오기
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();   // 우리는 username을 email로 쓰고 있음

        // 2) 그 이메일로 Member 조회
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("로그인 회원 정보를 찾을 수 없습니다. email=" + email));

        // 2) 날짜/시간 파싱
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

        String sleepStart = form.getSleepStart();
        String sleepEnd = form.getSleepEnd();

        LocalDateTime start = (sleepStart != null && !sleepStart.isEmpty())
                ? LocalDateTime.parse(sleepStart, formatter)
                : null;

        LocalDateTime end = (sleepEnd != null && !sleepEnd.isEmpty())
                ? LocalDateTime.parse(sleepEnd, formatter)
                : null;

        Integer durationMin = null;
        if (start != null && end != null) {
            long minutes = Duration.between(start, end).toMinutes();
            if (minutes < 0) minutes += 24 * 60;
            durationMin = (int) minutes;
        }

        // 3) 엔티티 생성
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

        // 4) 태그 문자열 → Tag 엔티티 리스트
        List<Tag> tags = tagService.parseAndFindExisting(form.getTags());
        tags.forEach(entry::addTag);

        entry.calculateSleepDuration(); // 필요 없으면 나중에 제거해도 됨

        diaryRepository.save(entry);

        // 플래시 메시지
        redirectAttributes.addFlashAttribute("successMessage", "수면 기록이 저장되었습니다.");

        return "redirect:/diary";
    }

    // 상세보기
    @GetMapping("/diary/{id}")
    public String detail(@PathVariable Long id, Model model) {
        DiaryEntry entry = diaryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("기록을 찾을 수 없습니다. id=" + id));

        // 🔒 내 글인지 확인
        checkOwnerOrThrow(entry);

        model.addAttribute("entry", entry);
        model.addAttribute("activeMenu", "diary");
        return "diary/detail";
    }

    // 수정 폼
    @GetMapping("/diary/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        DiaryEntry entry = diaryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("기록을 찾을 수 없습니다. id=" + id));

        // 🔒 내 글인지 확인
        checkOwnerOrThrow(entry);

        DiaryEntryForm form = new DiaryEntryForm();
        form.setTitle(entry.getTitle());
        form.setContent(entry.getContent());
        form.setDiaryDate(entry.getDiaryDate().toString());

        DateTimeFormatter dtFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

        if (entry.getSleepStart() != null) {
            form.setSleepStart(entry.getSleepStart().format(dtFormatter));
        }
        if (entry.getSleepEnd() != null) {
            form.setSleepEnd(entry.getSleepEnd().format(dtFormatter));
        }
        form.setSleepQuality(entry.getSleepQuality());

        String tagsText = entry.getDiaryTags().stream()
                .map(dt -> dt.getTag().getName())
                .collect(Collectors.joining(", "));
        form.setTags(tagsText);

        model.addAttribute("diaryEntryForm", form);
        model.addAttribute("entryId", id);

        // edit.html 사용
        return "diary/edit";
    }

    // 수정 처리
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
            // 에러 시에도 edit.html
            return "diary/edit";
        }

        DiaryEntry entry = diaryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("기록을 찾을 수 없습니다. id=" + id));

        // 🔒 내 글인지 확인
        checkOwnerOrThrow(entry);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

        String sleepStart = form.getSleepStart();
        String sleepEnd = form.getSleepEnd();

        LocalDateTime start = (sleepStart != null && !sleepStart.isEmpty())
                ? LocalDateTime.parse(sleepStart, formatter)
                : null;

        LocalDateTime end = (sleepEnd != null && !sleepEnd.isEmpty())
                ? LocalDateTime.parse(sleepEnd, formatter)
                : null;

        Integer durationMin = null;
        if (start != null && end != null) {
            long minutes = Duration.between(start, end).toMinutes();
            if (minutes < 0) minutes += 24 * 60;
            durationMin = (int) minutes;
        }

        entry.setTitle(form.getTitle());
        entry.setContent(form.getContent());
        entry.setDiaryDate(LocalDate.parse(form.getDiaryDate()));
        entry.setSleepStart(start);
        entry.setSleepEnd(end);
        entry.setSleepQuality(form.getSleepQuality());
        entry.setSleepDurationMin(durationMin);

        entry.clearTags();
        List<Tag> tags = tagService.parseAndFindExisting(form.getTags());
        tags.forEach(entry::addTag);

        diaryRepository.save(entry);

        redirectAttributes.addFlashAttribute("successMessage", "수면 기록이 수정되었습니다.");

        // 수정 후 상세 페이지로
        return "redirect:/diary/" + id;
    }

    // 삭제
    @PostMapping("/diary/{id}/delete")
    public String delete(@PathVariable Long id,
                         RedirectAttributes redirectAttributes) {
        DiaryEntry entry = diaryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("기록을 찾을 수 없습니다. id=" + id));

        // 🔒 내 글인지 확인
        checkOwnerOrThrow(entry);

        diaryRepository.delete(entry);

        redirectAttributes.addFlashAttribute("successMessage", "수면 기록이 삭제되었습니다.");

        return "redirect:/diary";
    }

    // 현재 로그인 email 가져오기 (username을 email로 쓰는 전제)
    private String getCurrentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        // 익명 로그인 방어
        if ("anonymousUser".equals(auth.getName())) {
            return null;
        }
        return auth.getName();
    }

    // ADMIN이면 예외적으로 통과시키고 싶을 때(선택)
    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ADMIN"));
    }

    // entry 주인이 아니면 막기
    private void checkOwnerOrThrow(DiaryEntry entry) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        String email = auth.getName();

        if (!entry.getMember().getEmail().equals(email)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "본인의 기록만 열람할 수 있습니다."
            );
        }
    }
}