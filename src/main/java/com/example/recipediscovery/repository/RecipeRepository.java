package com.example.recipediscovery.repository;

import com.example.recipediscovery.model.Recipe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    List<Recipe> findByUserId(Long userId);

    // user tìm kiếm
    @Query("select r from Recipe r " +
            "where r.userId = :userId " +
            "and (:categoryId is null or r.userCategoryId = :categoryId) " +
            "and (:kw = '' or lower(r.title) like lower(concat('%', :kw, '%'))) " +
            "order by r.createdAt desc")
    List<Recipe> searchUserRecipes(Long userId, Long categoryId, String kw);

    @Query("select distinct r from Recipe r " +
            "where r.userId = :userId " +
            "or r.id in (select rs.recipeId from RecipeShare rs where rs.targetUserId = :userId) " +
            "or r.id in (" +
            "   select rs.recipeId from RecipeShare rs " +
            "   where rs.circleId in (" +
            "       select m.circleId from KitchenCircleMember m where m.userId = :userId and m.status = 'ACTIVE'" +
            "   )" +
            ") " +
            "order by r.updatedAt desc")
    List<Recipe> findKitchenCircleFeed(@Param("userId") Long userId);

    @Query("select distinct r from Recipe r " +
            "where r.id in (select rs.recipeId from RecipeShare rs where rs.circleId = :circleId) " +
            "order by r.updatedAt desc")
    List<Recipe> findCircleFeed(@Param("circleId") Long circleId);

}
