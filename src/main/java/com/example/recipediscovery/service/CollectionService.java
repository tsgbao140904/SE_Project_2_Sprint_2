package com.example.recipediscovery.service;

import com.example.recipediscovery.model.Collection;
import com.example.recipediscovery.model.CollectionRecipe;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.repository.CollectionRecipeRepository;
import com.example.recipediscovery.repository.CollectionRepository;
import com.example.recipediscovery.repository.RecipeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CollectionService {

    private final CollectionRepository collRepo;
    private final CollectionRecipeRepository crRepo;
    private final RecipeRepository recipeRepo;

    public CollectionService(CollectionRepository collRepo,
                             CollectionRecipeRepository crRepo,
                             RecipeRepository recipeRepo) {
        this.collRepo = collRepo;
        this.crRepo = crRepo;
        this.recipeRepo = recipeRepo;
    }

    // ========== COLLECTION CRUD ==========

    public List<Collection> getByUser(Long userId) {
        return collRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Collection getByIdAndUser(Long id, Long userId) {
        return collRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy collection!"));
    }

    public Collection getByShareToken(String token) {
        return collRepo.findByShareToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Link chia sẻ không hợp lệ!"));
    }

    public Collection create(Long userId, String name, String description, String visibility) {
        String trimmed = name.trim().replaceAll("\\s+", " ");
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Tên collection không được để trống!");
        }
        if (collRepo.existsByUserIdAndNameIgnoreCase(userId, trimmed)) {
            throw new IllegalStateException("Collection '" + trimmed + "' đã tồn tại!");
        }

        Collection c = new Collection();
        c.setUserId(userId);
        c.setName(trimmed);
        c.setDescription(description);
        c.setVisibility(visibility != null ? visibility : "PRIVATE");
        return collRepo.save(c);
    }

    public Collection update(Long userId, Long id, String name, String description, String visibility) {
        Collection c = getByIdAndUser(id, userId);
        String trimmed = name.trim().replaceAll("\\s+", " ");
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Tên collection không được để trống!");
        }
        if (collRepo.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, trimmed, id)) {
            throw new IllegalStateException("Collection '" + trimmed + "' đã tồn tại!");
        }

        c.setName(trimmed);
        c.setDescription(description);
        if (visibility != null) c.setVisibility(visibility);
        return collRepo.save(c);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Collection c = getByIdAndUser(id, userId);
        collRepo.delete(c); // CASCADE xóa collection_recipes
    }

    // ========== SHARE ==========

    public String generateShareLink(Long userId, Long id) {
        Collection c = getByIdAndUser(id, userId);
        String token = UUID.randomUUID().toString().replace("-", "");
        c.setShareToken(token);
        c.setVisibility("SHARED");
        collRepo.save(c);
        return token;
    }

    // ========== RECIPE MANAGEMENT ==========

    public List<CollectionRecipe> getRecipesInCollection(Long collectionId) {
        return crRepo.findByCollectionIdOrderByAddedAtDesc(collectionId);
    }

    public long countRecipes(Long collectionId) {
        return crRepo.countByCollectionId(collectionId);
    }

    @Transactional
    public void addRecipe(Long userId, Long collectionId, Long recipeId) {
        // Verify owner
        getByIdAndUser(collectionId, userId);

        // Verify recipe exists
        recipeRepo.findById(recipeId)
                .orElseThrow(() -> new IllegalArgumentException("Công thức không tồn tại!"));

        if (crRepo.existsByCollectionIdAndRecipeId(collectionId, recipeId)) {
            throw new IllegalStateException("Công thức đã có trong collection!");
        }

        CollectionRecipe cr = new CollectionRecipe();
        cr.setCollectionId(collectionId);
        cr.setRecipeId(recipeId);
        crRepo.save(cr);
    }

    @Transactional
    public void removeRecipe(Long userId, Long collectionId, Long recipeId) {
        getByIdAndUser(collectionId, userId);
        crRepo.deleteByCollectionIdAndRecipeId(collectionId, recipeId);
    }
}
