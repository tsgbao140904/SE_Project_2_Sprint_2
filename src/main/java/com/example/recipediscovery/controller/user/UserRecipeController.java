package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.RecipeRequest;
import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.model.UserCategory;
import com.example.recipediscovery.service.KitchenCircleService;
import com.example.recipediscovery.service.RecipeService;
import com.example.recipediscovery.service.TagService;
import com.example.recipediscovery.service.UserCategoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/app/recipes")
public class UserRecipeController {

    private final RecipeService recipeService;
    private final UserCategoryService userCategoryService;
    private final KitchenCircleService kitchenCircleService;
    private final TagService tagService;

    public UserRecipeController(RecipeService recipeService,
            UserCategoryService userCategoryService,
            KitchenCircleService kitchenCircleService,
            TagService tagService) {
        this.recipeService = recipeService;
        this.userCategoryService = userCategoryService;
        this.kitchenCircleService = kitchenCircleService;
        this.tagService = tagService;
    }

    @GetMapping
    public String listRedirect() {
        return "redirect:/app/home";
    }

    @GetMapping("/new")
    public String newForm(HttpSession session, Model model) {

        SessionUser su = (SessionUser) session.getAttribute("USER");

        model.addAttribute("recipe", new RecipeRequest());
        model.addAttribute("categories", tagService.getActiveTags());
        model.addAttribute("allTags", tagService.getActiveTags());
        model.addAttribute("mode", "create");

        return "user/recipe-form";
    }

    @PostMapping("/new")
    public String create(@ModelAttribute("recipe") RecipeRequest req,
            HttpSession session) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        recipeService.createForUser(su.getId(), req);

        return "redirect:/app/home?created";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id,
            HttpSession session,
            Model model,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        Recipe r = recipeService.getById(id);

        // OWNERSHIP CHECK: only the owner can edit
        if (!r.getUserId().equals(su.getId())) {
            redirect.addFlashAttribute("error", "Bạn không có quyền chỉnh sửa công thức này!");
            return "redirect:/app/home";
        }

        RecipeRequest req = new RecipeRequest();
        req.setUserCategoryId(r.getUserCategoryId());
        req.setTagIds(tagService.getTagsByRecipe(id).stream()
                .map(com.example.recipediscovery.model.RecipeTag::getTagId)
                .toList());
        req.setTitle(r.getTitle());
        req.setIngredients(r.getIngredients());
        req.setInstructions(r.getInstructions());
        req.setCalories(r.getCalories());
        req.setProtein(r.getProtein());
        req.setCarb(r.getCarb());
        req.setFat(r.getFat());
        req.setCookingTime(r.getCookingTime());
        req.setServings(r.getServings());
        req.setImageUrl(r.getImageUrl());

        model.addAttribute("recipe", req);
        model.addAttribute("categories", tagService.getActiveTags());
        model.addAttribute("allTags", tagService.getActiveTags());
        model.addAttribute("mode", "edit");
        model.addAttribute("id", id);

        return "user/recipe-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
            @ModelAttribute("recipe") RecipeRequest req,
            HttpSession session,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        Recipe r = recipeService.getById(id);

        // OWNERSHIP CHECK: only the owner can update
        if (!r.getUserId().equals(su.getId())) {
            redirect.addFlashAttribute("error", "Bạn không có quyền cập nhật công thức này!");
            return "redirect:/app/home";
        }

        recipeService.updateForUser(id, req);
        return "redirect:/app/home?updated";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
            HttpSession session,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        Recipe r = recipeService.getById(id);

        // OWNERSHIP CHECK: only the owner can delete
        if (!r.getUserId().equals(su.getId())) {
            redirect.addFlashAttribute("error", "Bạn không có quyền xóa công thức này!");
            return "redirect:/app/home";
        }

        recipeService.deleteForUser(id);
        return "redirect:/app/home?deleted";
    }

    @PostMapping("/{id}/share")
    public String share(@PathVariable Long id,
            @RequestParam(required = false) String targetEmail,
            @RequestParam(required = false) Long circleId,
            @RequestParam(required = false) String message,
            HttpSession session,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";

        Recipe r = recipeService.getById(id);

        // OWNERSHIP CHECK: only the owner can share
        if (!r.getUserId().equals(su.getId())) {
            redirect.addFlashAttribute("error", "Bạn không có quyền chia sẻ công thức này!");
            return "redirect:/app/home";
        }

        try {
            kitchenCircleService.shareRecipe(su.getId(), id, targetEmail, circleId, message);
            redirect.addFlashAttribute("success", "Đã chia sẻ công thức vào Vòng Bếp.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/recipes/" + id;
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id,
            HttpSession session,
            Model model) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null)
            return "redirect:/login";

        Recipe r = recipeService.getById(id);

        boolean isOwner = r.getUserId().equals(su.getId());

        if (!isOwner && !kitchenCircleService.canViewRecipe(id, su.getId())) {
            return "redirect:/app/home";
        }

        model.addAttribute("recipe", r);
        model.addAttribute("isOwner", isOwner);
        model.addAttribute("circles", kitchenCircleService.getOwnedCircles(su.getId()));
        model.addAttribute("recipeShares", kitchenCircleService.getSharesForRecipe(su.getId(), id));
        model.addAttribute("recipeTags", tagService.getTagsByRecipe(id).stream()
                .map(com.example.recipediscovery.model.RecipeTag::getTag)
                .filter(java.util.Objects::nonNull)
                .toList());

        return "user/recipe-detail";
    }

}
