package com.example.recipediscovery.service;

import com.example.recipediscovery.model.MealPlan;
import com.example.recipediscovery.model.MealPlanItem;
import com.example.recipediscovery.model.Recipe;
import com.example.recipediscovery.repository.MealPlanItemRepository;
import com.example.recipediscovery.repository.MealPlanRepository;
import com.example.recipediscovery.repository.RecipeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class MealPlanService {

    private final MealPlanRepository mealPlanRepo;
    private final MealPlanItemRepository itemRepo;
    private final RecipeRepository recipeRepo;

    public MealPlanService(MealPlanRepository mealPlanRepo,
                           MealPlanItemRepository itemRepo,
                           RecipeRepository recipeRepo) {
        this.mealPlanRepo = mealPlanRepo;
        this.itemRepo = itemRepo;
        this.recipeRepo = recipeRepo;
    }

    /**
     * Lấy hoặc tạo mới MealPlan cho tuần hiện tại (tuần bắt đầu từ Thứ 2)
     */
    public MealPlan getOrCreateCurrentWeekPlan(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY); // Thứ 2

        Optional<MealPlan> existing = mealPlanRepo.findByUserIdAndWeekStartDate(userId, weekStart);
        return existing.orElseGet(() -> {
            MealPlan plan = new MealPlan();
            plan.setUserId(userId);
            plan.setWeekStartDate(weekStart);
            return mealPlanRepo.save(plan);
        });
    }

    /**
     * Lấy toàn bộ items của 1 plan
     */
    public List<MealPlanItem> getItemsByPlan(Long planId) {
        // FIX: dùng findByMealPlan_Id
        return itemRepo.findByMealPlan_Id(planId);
    }

    /**
     * Thêm hoặc cập nhật món vào lịch
     */
    @Transactional
    public void updateMeal(Long planId, Integer dayOfWeek, String mealType, Long recipeId) {
        MealPlan plan = mealPlanRepo.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy plan"));

        Recipe recipe = recipeId != null ? recipeRepo.findById(recipeId).orElse(null) : null;

        // FIX: dùng findByMealPlan_Id
        List<MealPlanItem> items = itemRepo.findByMealPlan_Id(planId);

        Optional<MealPlanItem> existing = items.stream()
                .filter(item -> item.getDayOfWeek().equals(dayOfWeek) && item.getMealType().equals(mealType))
                .findFirst();

        if (existing.isPresent()) {
            MealPlanItem item = existing.get();
            if (recipe == null) {
                itemRepo.delete(item); // xóa nếu bỏ trống
            } else {
                item.setRecipe(recipe);
                snapshotNutrition(item, recipe);
                itemRepo.save(item);
            }
        } else {
            if (recipe != null) {
                MealPlanItem item = new MealPlanItem();
                item.setMealPlan(plan);
                item.setDayOfWeek(dayOfWeek);
                item.setMealType(mealType);
                item.setRecipe(recipe);
                snapshotNutrition(item, recipe);
                itemRepo.save(item);
            }
        }
    }

    /**
     * Snapshot nutrition data from recipe vào meal plan item
     */
    private void snapshotNutrition(MealPlanItem item, Recipe recipe) {
        item.setSnapshotCalories(recipe.getCalories());
        item.setSnapshotProtein(recipe.getProtein());
        item.setSnapshotCarb(recipe.getCarb());
        item.setSnapshotFat(recipe.getFat());
        item.setSnapshotServings(recipe.getServings());
        if (item.getQuantity() == null) item.setQuantity(1);
    }

    /**
     * Xóa món
     */
    @Transactional
    public void removeMeal(Long planId, Integer dayOfWeek, String mealType) {
        updateMeal(planId, dayOfWeek, mealType, null);
    }
}
