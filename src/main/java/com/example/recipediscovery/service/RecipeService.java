package com.example.recipediscovery.service;

import com.example.recipediscovery.dto.RecipeRequest;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.repository.RecipeRepository;
import com.example.recipediscovery.repository.RecipeTagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepo;
    private final RecipeTagRepository recipeTagRepo;
    private final TagService tagService;

    public RecipeService(RecipeRepository recipeRepo,
                         RecipeTagRepository recipeTagRepo,
                         TagService tagService) {
        this.recipeRepo = recipeRepo;
        this.recipeTagRepo = recipeTagRepo;
        this.tagService = tagService;
    }

    // Lấy công thức theo user
    public List<Recipe> getRecipesByUser(Long userId) {
        return recipeRepo.findByUserId(userId);
    }

    // Tìm kiếm + lọc theo tag "Khám phá ẩm thực"
    public List<Recipe> searchUserRecipes(Long userId,
                                          String keyword,
                                          Long tagId) {

        if (keyword == null) keyword = "";
        String kwTrim = keyword.trim();

        List<Recipe> recipes;
        if (kwTrim.isEmpty()) {
            recipes = getRecipesByUser(userId);
        } else {
            recipes = recipeRepo.searchUserRecipes(userId, null, kwTrim);
        }

        if (tagId == null) {
            return recipes;
        }

        java.util.Set<Long> recipeIds = recipeTagRepo.findByTagId(tagId).stream()
                .map(com.example.recipediscovery.model.RecipeTag::getRecipeId)
                .collect(java.util.stream.Collectors.toSet());
        return recipes.stream().filter(r -> recipeIds.contains(r.getId())).toList();
    }

    public List<Recipe> getRecipeSearchSuggestions(Long userId) {
        return getRecipesByUser(userId);
    }

    public java.util.Map<Long, List<com.example.recipediscovery.model.Tag>> getTagMap(List<Recipe> recipes) {
        if (recipes == null || recipes.isEmpty()) {
            return java.util.Map.of();
        }
        List<Long> recipeIds = recipes.stream().map(Recipe::getId).toList();
        return recipeTagRepo.findByRecipeIdIn(recipeIds).stream()
                .filter(rt -> rt.getTag() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        com.example.recipediscovery.model.RecipeTag::getRecipeId,
                        java.util.stream.Collectors.mapping(com.example.recipediscovery.model.RecipeTag::getTag,
                                java.util.stream.Collectors.toList())
                ));
    }

    public List<Recipe> filterByTitleAndTag(List<Recipe> recipes, String keyword, Long tagId) {
        List<Recipe> filtered = recipes == null ? List.of() : recipes;
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim().toLowerCase(java.util.Locale.ROOT);
            filtered = filtered.stream()
                    .filter(r -> r.getTitle() != null && r.getTitle().toLowerCase(java.util.Locale.ROOT).contains(kw))
                    .toList();
        }
        if (tagId != null) {
            java.util.Set<Long> recipeIds = recipeTagRepo.findByTagId(tagId).stream()
                    .map(com.example.recipediscovery.model.RecipeTag::getRecipeId)
                    .collect(java.util.stream.Collectors.toSet());
            filtered = filtered.stream().filter(r -> recipeIds.contains(r.getId())).toList();
        }
        return filtered;
    }

    public List<Recipe> getRecipesByTag(Long tagId) {
        if (tagId == null) {
            return List.of();
        }
        return recipeTagRepo.findByTagId(tagId).stream()
                .map(com.example.recipediscovery.model.RecipeTag::getRecipe)
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    public Recipe getById(Long id) {
        return recipeRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy công thức"));
    }

    @Transactional
    public Recipe createForUser(Long userId, RecipeRequest req) {
        Recipe r = new Recipe();
        r.setUserId(userId);

        Timestamp now = new Timestamp(System.currentTimeMillis());
        r.setCreatedAt(now);
        r.setUpdatedAt(now);

        applyRequestToEntity(req, r);
        Recipe saved = recipeRepo.save(r);
        tagService.setRecipeTags(saved.getId(), req.getTagIds());
        return saved;
    }

    @Transactional
    public Recipe updateForUser(Long id, RecipeRequest req) {
        Recipe r = getById(id);
        r.setUpdatedAt(new Timestamp(System.currentTimeMillis()));

        applyRequestToEntity(req, r);
        Recipe saved = recipeRepo.save(r);
        tagService.setRecipeTags(saved.getId(), req.getTagIds());
        return saved;
    }

    public void deleteForUser(Long id) {
        recipeRepo.deleteById(id);
    }

    // ================== helpers ==================
    private void applyRequestToEntity(RecipeRequest req, Recipe r) {

        r.setUserCategoryId(null);

        r.setTitle(req.getTitle());
        r.setIngredients(req.getIngredients());
        r.setInstructions(req.getInstructions());
        r.setCalories(req.getCalories());
        r.setProtein(req.getProtein());
        r.setCarb(req.getCarb());
        r.setFat(req.getFat());
        r.setCookingTime(req.getCookingTime());
        r.setServings(req.getServings());

        String finalUrl = handleImage(req.getImageUrl(), req.getImageFile());
        if (finalUrl != null && finalUrl.length() > 500) {
            finalUrl = finalUrl.substring(0, 500);
        }
        r.setImageUrl(finalUrl);
    }

    private String handleImage(String urlFromInput, MultipartFile file) {
        if (file != null && !file.isEmpty()) {
            try {
                String rootDir = System.getProperty("user.dir");
                File uploadDir = new File(rootDir, "uploads");

                if (!uploadDir.exists()) uploadDir.mkdirs();

                String originalName = file.getOriginalFilename();
                if (originalName == null) originalName = "image";

                String clean = originalName.replaceAll("[^a-zA-Z0-9\\.\\-_]", "_");
                String fileName = UUID.randomUUID() + "_" + clean;

                File dest = new File(uploadDir, fileName);
                file.transferTo(dest);

                return "/images/" + fileName;

            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        if (urlFromInput == null) return null;
        String trimmed = urlFromInput.trim();
        if (trimmed.isEmpty()) return null;

        return trimmed;
    }
}
