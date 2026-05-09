package com.example.recipediscovery.controller.user;

import com.example.recipediscovery.dto.SessionUser;
import com.example.recipediscovery.model.MealPlan;
import com.example.recipediscovery.service.MealPlanService;
import com.example.recipediscovery.service.NutritionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/app/api/nutrition")
public class NutritionController {

    private final NutritionService nutritionService;
    private final MealPlanService mealPlanService;

    public NutritionController(NutritionService nutritionService, MealPlanService mealPlanService) {
        this.nutritionService = nutritionService;
        this.mealPlanService = mealPlanService;
    }

    @GetMapping("/weekly")
    public Map<String, Object> weeklySummary(HttpSession session) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return Map.of("error", "Unauthorized");
        MealPlan plan = mealPlanService.getOrCreateCurrentWeekPlan(su.getId());
        return nutritionService.getWeeklyNutrition(plan.getId());
    }

    @GetMapping("/daily/{dayOfWeek}")
    public Map<String, Object> dailyDetail(@PathVariable int dayOfWeek, HttpSession session) {
        SessionUser su = (SessionUser) session.getAttribute("USER");
        if (su == null) return Map.of("error", "Unauthorized");
        MealPlan plan = mealPlanService.getOrCreateCurrentWeekPlan(su.getId());
        return nutritionService.getDailyNutrition(plan.getId(), dayOfWeek);
    }
}
