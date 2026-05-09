package com.example.recipediscovery.service;

import com.example.recipediscovery.model.RecipeTag;
import com.example.recipediscovery.model.Tag;
import com.example.recipediscovery.repository.RecipeTagRepository;
import com.example.recipediscovery.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class TagService {

    private final TagRepository tagRepo;
    private final RecipeTagRepository recipeTagRepo;

    public TagService(TagRepository tagRepo, RecipeTagRepository recipeTagRepo) {
        this.tagRepo = tagRepo;
        this.recipeTagRepo = recipeTagRepo;
    }

    // ========== ADMIN CRUD ==========

    public List<Tag> getAllTags() {
        return tagRepo.findAllByOrderByNameAsc();
    }

    public List<Tag> getActiveTags() {
        return tagRepo.findByIsActiveTrueOrderByNameAsc();
    }

    public Tag getById(Long id) {
        return tagRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tag!"));
    }

    public Tag create(String name, String colorCode) {
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Tên tag không được để trống!");
        }
        if (tagRepo.existsByNameIgnoreCase(trimmed)) {
            throw new IllegalStateException("Tag '" + trimmed + "' đã tồn tại!");
        }

        Tag tag = new Tag();
        tag.setName(trimmed);
        tag.setSlug(generateSlug(trimmed));
        if (colorCode != null && !colorCode.isBlank()) {
            tag.setColorCode(colorCode);
        }
        return tagRepo.save(tag);
    }

    public Tag update(Long id, String name, String colorCode) {
        Tag tag = getById(id);
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Tên tag không được để trống!");
        }
        if (tagRepo.existsByNameIgnoreCaseAndIdNot(trimmed, id)) {
            throw new IllegalStateException("Tag '" + trimmed + "' đã tồn tại!");
        }

        tag.setName(trimmed);
        tag.setSlug(generateSlug(trimmed));
        if (colorCode != null && !colorCode.isBlank()) {
            tag.setColorCode(colorCode);
        }
        return tagRepo.save(tag);
    }

    public void toggleActive(Long id) {
        Tag tag = getById(id);
        tag.setIsActive(!tag.getIsActive());
        tagRepo.save(tag);
    }

    public void delete(Long id) {
        Tag tag = getById(id);
        tagRepo.delete(tag);
    }

    // ========== RECIPE-TAG ASSOCIATION ==========

    public List<RecipeTag> getTagsByRecipe(Long recipeId) {
        return recipeTagRepo.findByRecipeId(recipeId);
    }

    @Transactional
    public void setRecipeTags(Long recipeId, List<Long> tagIds) {
        recipeTagRepo.deleteByRecipeId(recipeId);
        recipeTagRepo.flush();
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }

        for (Long tagId : new LinkedHashSet<>(tagIds)) {
            if (tagId != null && tagRepo.existsById(tagId)) {
                RecipeTag rt = new RecipeTag();
                rt.setRecipeId(recipeId);
                rt.setTagId(tagId);
                recipeTagRepo.save(rt);
            }
        }
    }

    // ========== SLUG GENERATION (VIETNAMESE SUPPORT) ==========

    public String generateSlug(String input) {
        if (input == null || input.isBlank()) return "";

        // Normalize Unicode → decompose diacritics
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);

        // Xử lý đặc biệt cho tiếng Việt: đ → d, Đ → d
        normalized = normalized.replace('đ', 'd').replace('Đ', 'd');

        // Remove diacritical marks
        Pattern diacriticsPattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        String stripped = diacriticsPattern.matcher(normalized).replaceAll("");

        // Lowercase
        String lower = stripped.toLowerCase();

        // Replace non-alphanumeric with hyphens
        String slugified = lower.replaceAll("[^a-z0-9]+", "-");

        // Remove leading/trailing hyphens
        slugified = slugified.replaceAll("^-+|-+$", "");

        // Handle collision
        String baseSlug = slugified;
        int counter = 1;
        while (tagRepo.existsBySlug(slugified)) {
            slugified = baseSlug + "-" + (++counter);
        }

        return slugified;
    }
}
