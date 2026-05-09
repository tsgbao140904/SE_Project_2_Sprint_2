package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.model.Collection;
import com.example.recipediscovery.model.CollectionRecipe;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.service.CollectionService;
import com.example.recipediscovery.service.RecipeService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class CollectionController {

    private final CollectionService collService;
    private final RecipeService recipeService;

    public CollectionController(CollectionService collService, RecipeService recipeService) {
        this.collService = collService;
        this.recipeService = recipeService;
    }

    @GetMapping("/app/collections")
    public String list(HttpSession session, Model model) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        List<Collection> collections = collService.getByUser(su.getId());
        model.addAttribute("collections", collections);
        // Thêm recipe count cho mỗi collection
        java.util.Map<Long, Long> countMap = new java.util.HashMap<>();
        for (Collection c : collections) {
            countMap.put(c.getId(), collService.countRecipes(c.getId()));
        }
        model.addAttribute("recipeCounts", countMap);
        return "user/collections";
    }

    @GetMapping("/app/collections/new")
    public String newForm(Model model) {
        model.addAttribute("mode", "create");
        return "user/collection-form";
    }

    @PostMapping("/app/collections/new")
    public String create(@RequestParam String name,
                         @RequestParam(required = false) String description,
                         @RequestParam(defaultValue = "PRIVATE") String visibility,
                         HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        try {
            collService.create(su.getId(), name, description, visibility);
            redirect.addFlashAttribute("success", "Đã tạo collection!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/collections";
    }

    @GetMapping("/app/collections/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        Collection c = collService.getByIdAndUser(id, su.getId());
        List<CollectionRecipe> items = collService.getRecipesInCollection(id);
        List<Recipe> userRecipes = recipeService.getRecipesByUser(su.getId());
        model.addAttribute("collection", c);
        model.addAttribute("items", items);
        model.addAttribute("userRecipes", userRecipes);
        return "user/collection-detail";
    }

    @GetMapping("/app/collections/{id}/edit")
    public String editForm(@PathVariable Long id, HttpSession session, Model model) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        model.addAttribute("collection", collService.getByIdAndUser(id, su.getId()));
        model.addAttribute("mode", "edit");
        return "user/collection-form";
    }

    @PostMapping("/app/collections/{id}/edit")
    public String update(@PathVariable Long id, @RequestParam String name,
                         @RequestParam(required = false) String description,
                         @RequestParam(defaultValue = "PRIVATE") String visibility,
                         HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        try {
            collService.update(su.getId(), id, name, description, visibility);
            redirect.addFlashAttribute("success", "Đã cập nhật!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/collections/" + id;
    }

    @PostMapping("/app/collections/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        collService.delete(su.getId(), id);
        redirect.addFlashAttribute("success", "Đã xóa collection!");
        return "redirect:/app/collections";
    }

    @PostMapping("/app/collections/{id}/recipes/add")
    public String addRecipe(@PathVariable Long id, @RequestParam Long recipeId,
                            HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        try {
            collService.addRecipe(su.getId(), id, recipeId);
            redirect.addFlashAttribute("success", "Đã thêm công thức!");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/app/collections/" + id;
    }

    @PostMapping("/app/collections/{id}/recipes/{recipeId}/remove")
    public String removeRecipe(@PathVariable Long id, @PathVariable Long recipeId,
                               HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        collService.removeRecipe(su.getId(), id, recipeId);
        redirect.addFlashAttribute("success", "Đã xóa công thức khỏi collection!");
        return "redirect:/app/collections/" + id;
    }

    @PostMapping("/app/collections/{id}/share")
    public String share(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return "redirect:/login";
        String token = collService.generateShareLink(su.getId(), id);
        redirect.addFlashAttribute("shareLink", "/shared/collections/" + token);
        return "redirect:/app/collections/" + id;
    }

    // Public share view
    @GetMapping("/shared/collections/{token}")
    public String viewShared(@PathVariable String token, Model model) {
        Collection c = collService.getByShareToken(token);
        List<CollectionRecipe> items = collService.getRecipesInCollection(c.getId());
        model.addAttribute("collection", c);
        model.addAttribute("items", items);
        model.addAttribute("isShared", true);
        return "user/collection-detail";
    }
}
