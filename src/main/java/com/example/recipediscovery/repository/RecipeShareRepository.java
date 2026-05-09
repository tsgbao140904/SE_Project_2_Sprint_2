package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.RecipeShare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RecipeShareRepository extends JpaRepository<RecipeShare, Long> {
    boolean existsByRecipeIdAndTargetUserId(Long recipeId, Long targetUserId);
    boolean existsByRecipeIdAndCircleId(Long recipeId, Long circleId);
    boolean existsByRecipeIdAndTargetUserIdOrRecipeIdAndCircleIdIn(Long recipeIdForUser,
                                                                   Long targetUserId,
                                                                   Long recipeIdForCircle,
                                                                   List<Long> circleIds);
    List<RecipeShare> findByRecipeIdOrderByCreatedAtDesc(Long recipeId);

    @Query("select count(distinct rs.id) from RecipeShare rs where rs.ownerId = :ownerId")
    long countByOwnerId(Long ownerId);
}
