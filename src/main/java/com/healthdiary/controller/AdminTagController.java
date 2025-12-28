package com.healthdiary.controller;

import com.healthdiary.domain.Tag;
import com.healthdiary.repository.TagTypeRepository;
import com.healthdiary.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/tags")
public class AdminTagController {

    private final TagService tagService;
    private final TagTypeRepository tagTypeRepository;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("tags", tagService.findAll());
        return "admin/tag/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("tag", Tag.builder().build());  // 폼 바인딩용 Tag 엔티티
        model.addAttribute("types", tagTypeRepository.findAllByOrderByTypeNameAsc());
        return "admin/tag/new";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("tag") Tag tag,
            BindingResult bindingResult,
            @RequestParam("typeId") Long typeId,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("types", tagTypeRepository.findAllByOrderByTypeNameAsc());
            return "admin/tag/new";
        }

        tagService.create(tag, typeId);
        return "redirect:/admin/tags";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Tag tag = tagService.findById(id);

        model.addAttribute("tag", tag);
        model.addAttribute("types", tagTypeRepository.findAllByOrderByTypeNameAsc());
        return "admin/tag/edit";
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable Long id,
            @Valid @ModelAttribute("tag") Tag formTag,
            BindingResult bindingResult,
            @RequestParam("typeId") Long typeId,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("types", tagTypeRepository.findAllByOrderByTypeNameAsc());
            return "admin/tag/edit";
        }

        tagService.update(id, formTag, typeId);
        return "redirect:/admin/tags";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        tagService.delete(id);
        return "redirect:/admin/tags";
    }
}