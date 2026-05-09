package com.example.recipediscovery.service;

import com.example.recipediscovery.model.MealPlanItem;
import com.example.recipediscovery.repository.MealPlanItemRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class NutritionService {

    private final MealPlanItemRepository itemRepo;

    public NutritionService(MealPlanItemRepository itemRepo) {
        this.itemRepo = itemRepo;
    }

    public Map<String, Object> getDailyNutrition(Long planId, int dayOfWeek) {
        List<MealPlanItem> items = itemRepo.findByMealPlan_Id(planId);
        int totalCal = 0;
        BigDecimal totalP = BigDecimal.ZERO, totalC = BigDecimal.ZERO, totalF = BigDecimal.ZERO;

        for (MealPlanItem item : items) {
            if (item.getDayOfWeek() != dayOfWeek) continue;
            int qty = item.getQuantity() != null ? item.getQuantity() : 1;
            int srv = item.getSnapshotServings() != null && item.getSnapshotServings() > 0 ? item.getSnapshotServings() : 1;
            if (item.getSnapshotCalories() != null) totalCal += (item.getSnapshotCalories() * qty) / srv;
            if (item.getSnapshotProtein() != null) totalP = totalP.add(item.getSnapshotProtein().multiply(BigDecimal.valueOf(qty)).divide(BigDecimal.valueOf(srv), 2, RoundingMode.HALF_UP));
            if (item.getSnapshotCarb() != null) totalC = totalC.add(item.getSnapshotCarb().multiply(BigDecimal.valueOf(qty)).divide(BigDecimal.valueOf(srv), 2, RoundingMode.HALF_UP));
            if (item.getSnapshotFat() != null) totalF = totalF.add(item.getSnapshotFat().multiply(BigDecimal.valueOf(qty)).divide(BigDecimal.valueOf(srv), 2, RoundingMode.HALF_UP));
        }
        return Map.of("calories", totalCal, "protein", totalP, "carb", totalC, "fat", totalF);
    }

    public Map<String, Object> getWeeklyNutrition(Long planId) {
        List<Integer> cals = new ArrayList<>();
        List<BigDecimal> prots = new ArrayList<>(), carbs = new ArrayList<>(), fats = new ArrayList<>();
        int wCal = 0; BigDecimal wP = BigDecimal.ZERO, wC = BigDecimal.ZERO, wF = BigDecimal.ZERO;

        for (int d = 1; d <= 7; d++) {
            Map<String, Object> daily = getDailyNutrition(planId, d);
            int c = (int) daily.get("calories"); BigDecimal p = (BigDecimal) daily.get("protein");
            BigDecimal cb = (BigDecimal) daily.get("carb"); BigDecimal f = (BigDecimal) daily.get("fat");
            cals.add(c); prots.add(p); carbs.add(cb); fats.add(f);
            wCal += c; wP = wP.add(p); wC = wC.add(cb); wF = wF.add(f);
        }
        Map<String, Object> r = new HashMap<>();
        r.put("days", List.of("T2","T3","T4","T5","T6","T7","CN"));
        r.put("calories", cals); r.put("protein", prots); r.put("carb", carbs); r.put("fat", fats);
        r.put("weekTotalCalories", wCal); r.put("weekTotalProtein", wP);
        r.put("weekTotalCarb", wC); r.put("weekTotalFat", wF);
        r.put("avgDailyCalories", wCal / 7);
        return r;
    }
}
