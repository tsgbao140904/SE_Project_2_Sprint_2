package com.example.recipediscovery.controller.admin;

import com.example.recipediscovery.model.RecipeTag;
import com.example.recipediscovery.model.Tag;
import com.example.recipediscovery.service.TagService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/tags")
public class AdminTagController {

    private final TagService tagService;

    public AdminTagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("tags", tagService.getAllTags());
        model.addAttribute("activePage", "tags");
        return "admin/tags/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("tag", new Tag());
        model.addAttribute("mode", "create");
        return "admin/tags/form";
    }

    @PostMapping("/create")
    public String create(@RequestParam String name,
                         @RequestParam(required = false) String colorCode,
                         RedirectAttributes redirect) {
        try {
            tagService.create(name, colorCode);
            redirect.addFlashAttribute("success", "Đã tạo tag thành công!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/tags";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("tag", tagService.getById(id));
        model.addAttribute("mode", "edit");
        return "admin/tags/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam String name,
                         @RequestParam(required = false) String colorCode,
                         RedirectAttributes redirect) {
        try {
            tagService.update(id, name, colorCode);
            redirect.addFlashAttribute("success", "Đã cập nhật tag!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/tags";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes redirect) {
        tagService.toggleActive(id);
        redirect.addFlashAttribute("success", "Đã thay đổi trạng thái tag!");
        return "redirect:/admin/tags";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            tagService.delete(id);
            redirect.addFlashAttribute("success", "Đã xóa tag!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Không thể xóa: " + e.getMessage());
        }
        return "redirect:/admin/tags";
    }
}
