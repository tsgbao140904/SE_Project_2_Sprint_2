package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.CollectionRecipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CollectionRecipeRepository extends JpaRepository<CollectionRecipe, Long> {

    List<CollectionRecipe> findByCollectionIdOrderByAddedAtDesc(Long collectionId);

    boolean existsByCollectionIdAndRecipeId(Long collectionId, Long recipeId);

    void deleteByCollectionIdAndRecipeId(Long collectionId, Long recipeId);

    long countByCollectionId(Long collectionId);
}
