package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.service.TagService;
import com.example.recipediscovery.service.UserCategoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/app/categories")   // prefix chung
public class UserCategoryController {

    private final UserCategoryService userCategoryService;
    private final TagService tagService;

    public UserCategoryController(UserCategoryService userCategoryService, TagService tagService) {
        this.userCategoryService = userCategoryService;
        this.tagService = tagService;
    }

    // 1) LIST PAGE
    @GetMapping
    public String list(HttpSession session, Model model) {

        SessionUser su = (SessionUser) session.getAttribute("USER");

        model.addAttribute("categories", tagService.getActiveTags());

        return "user/category-manage";
    }

    // 2) CREATE FORM
    @GetMapping("/create")
    public String createForm(Model model) {

        return "redirect:/app/categories";
    }

    // 3) HANDLE CREATE
    @PostMapping("/create")
    public String create(@RequestParam String name,
                         @RequestParam(required = false) String icon,
                         @RequestParam(required = false) String color,
                         HttpSession session) {

        SessionUser su = (SessionUser) session.getAttribute("USER");

        return "redirect:/app/categories";
    }

    // 4) EDIT FORM
    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id,
                           HttpSession session,
                           Model model) {

        SessionUser su = (SessionUser) session.getAttribute("USER");

        return "redirect:/app/categories";
    }

    // 5) HANDLE UPDATE
    @PostMapping("/edit/{id}")
    public String update(@PathVariable Long id,
                         @RequestParam String name,
                         @RequestParam(required = false) String icon,
                         @RequestParam(required = false) String color,
                         HttpSession session) {

        SessionUser su = (SessionUser) session.getAttribute("USER");

        return "redirect:/app/categories";
    }

    // 6) DELETE
    @GetMapping("/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session) {

        SessionUser su = (SessionUser) session.getAttribute("USER");

        return "redirect:/app/categories";
    }
}
