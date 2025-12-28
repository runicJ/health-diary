package com.healthdiary.controller;

import com.healthdiary.domain.TagType;
import com.healthdiary.repository.TagTypeRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/types")
public class AdminTypeController {

    private final TagTypeRepository tagTypeRepository;

    /**
     * 태그 타입 목록
     */
    @GetMapping
    public String list(Model model) {
        List<TagType> types = tagTypeRepository.findAllByOrderByTypeNameAsc();
        model.addAttribute("types", types);
        return "admin/types/list";
    }

    /**
     * 신규 생성 폼
     */
    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("typeId", null);          // 폼에서 신규/수정 구분용
        model.addAttribute("typeForm", new TypeForm());
        return "admin/types/form";
    }

    /**
     * 신규 저장
     */
    @PostMapping("/new")
    public String create(
            @ModelAttribute("typeForm") @Valid TypeForm form,
            BindingResult bindingResult,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("typeId", null);
            return "admin/types/form";
        }

        TagType type = TagType.builder()
                .code(form.getCode())
                .typeName(form.getName())
                .description(form.getDescription())
                .emoji(form.getEmoji())
                .defaultColor(form.getDefaultColor())
                .build();

        tagTypeRepository.save(type);

        return "redirect:/admin/types";
    }

    /**
     * 수정 폼
     */
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        TagType type = tagTypeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("태그 타입을 찾을 수 없습니다. id=" + id));

        TypeForm form = new TypeForm();
        form.setCode(type.getCode());
        form.setName(type.getTypeName());
        form.setDescription(type.getDescription());
        form.setEmoji(type.getEmoji());
        form.setDefaultColor(type.getDefaultColor());

        model.addAttribute("typeId", id);
        model.addAttribute("typeForm", form);

        return "admin/types/form";
    }

    /**
     * 수정 저장
     */
    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable Long id,
            @ModelAttribute("typeForm") @Valid TypeForm form,
            BindingResult bindingResult,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("typeId", id);
            return "admin/types/form";
        }

        TagType type = tagTypeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("태그 타입을 찾을 수 없습니다. id=" + id));

        type.setCode(form.getCode());
        type.setTypeName(form.getName());
        type.setDescription(form.getDescription());
        type.setEmoji(form.getEmoji());
        type.setDefaultColor(form.getDefaultColor());

        tagTypeRepository.save(type);

        return "redirect:/admin/types";
    }

    /**
     * 삭제
     */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        TagType type = tagTypeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("태그 타입을 찾을 수 없습니다. id=" + id));

        // TODO: 나중에 연관 Tag가 있을 때 삭제 정책 정할 수 있음
        tagTypeRepository.delete(type);

        return "redirect:/admin/types";
    }

    /**
     * 폼 전용 DTO
     */
    @Data
    public static class TypeForm {

        @NotBlank(message = "코드를 입력해주세요. (예: EMOTION)")
        private String code;

        @NotBlank(message = "이름을 입력해주세요. (예: 감정)")
        private String name;

        private String description;

        private String emoji;

        // 예: #FF8A80
        private String defaultColor;
    }
}