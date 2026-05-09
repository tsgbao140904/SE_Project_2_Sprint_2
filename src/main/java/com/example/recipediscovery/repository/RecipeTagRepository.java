package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.RecipeTag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecipeTagRepository extends JpaRepository<RecipeTag, Long> {

    List<RecipeTag> findByRecipeId(Long recipeId);

    List<RecipeTag> findByTagId(Long tagId);

    void deleteByRecipeIdAndTagId(Long recipeId, Long tagId);

    void deleteByRecipeId(Long recipeId);

    boolean existsByRecipeIdAndTagId(Long recipeId, Long tagId);

    List<RecipeTag> findByRecipeIdIn(List<Long> recipeIds);
}
