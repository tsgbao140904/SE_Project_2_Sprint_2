package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.service.CollectionService;
import com.example.recipediscovery.service.RecipeService;
import com.example.recipediscovery.service.TagService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller chính cho người dùng (User)
 * - Trang chủ cá nhân
 * - Tính toán dinh dưỡng
 */
@Controller
public class UserController {

    // ============================== DEPENDENCIES ==============================
    private final RecipeService recipeService;
    private final TagService tagService;
    private final CollectionService collectionService;

    // ============================== CONSTRUCTOR ==============================
    public UserController(RecipeService recipeService,
                          TagService tagService,
                          CollectionService collectionService) {
        this.recipeService = recipeService;
        this.tagService = tagService;
        this.collectionService = collectionService;
    }

    // ============================== PAGE ROUTES ==============================

    /**
     * Trang chủ cá nhân - Danh sách công thức của người dùng
     */
    @GetMapping("/app/home")
    public String home(@RequestParam(required = false) String q,
                       @RequestParam(name = "tagId", required = false) Long tagId,
                       @RequestParam(defaultValue = "0") int page,
                       HttpSession session,
                       Model model) {

        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) {
            return "redirect:/login";
        }

        List<Recipe> allRecipes = recipeService.searchUserRecipes(su.getId(), q, tagId);
        int pageSize = 12;
        int totalRecipes = allRecipes.size();
        int totalPages = Math.max(1, (int) Math.ceil(totalRecipes / (double) pageSize));
        page = Math.max(0, Math.min(page, totalPages - 1));
        int start = page * pageSize;
        int end = Math.min(start + pageSize, totalRecipes);
        List<Recipe> recipes = totalRecipes == 0 ? List.of() : allRecipes.subList(start, end);

        var collections = collectionService.getByUser(su.getId());
        java.util.Map<Long, Long> countMap = new java.util.HashMap<>();
        for (var c : collections) {
            countMap.put(c.getId(), collectionService.countRecipes(c.getId()));
        }

        model.addAttribute("categories", tagService.getActiveTags());
        model.addAttribute("allTags", tagService.getActiveTags());
        model.addAttribute("recipes", recipes);
        model.addAttribute("recipeTagMap", recipeService.getTagMap(recipes));
        model.addAttribute("collections", collections);
        model.addAttribute("recipeCounts", countMap);
        var searchSuggestionRecipes = recipeService.getRecipeSearchSuggestions(su.getId());
        model.addAttribute("searchSuggestions", searchSuggestionRecipes.stream().map(Recipe::getTitle).distinct().toList());
        model.addAttribute("searchSuggestionRecipes", searchSuggestionRecipes);
        model.addAttribute("keyword", q);
        model.addAttribute("tagId", tagId);
        model.addAttribute("pageNum", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalRecipes", totalRecipes);

        return "user/home";
    }

    /**
     * Trang tính toán nhu cầu dinh dưỡng
     */
    @GetMapping("/app/nutrition-calculator")
    public String nutritionCalculator(HttpSession session) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        return (su == null) ? "redirect:/login" : "user/nutrition-calculator";
    }
}
