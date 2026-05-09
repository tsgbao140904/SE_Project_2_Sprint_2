// MealPlanItem.java
package com.example.recipediscovery.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "meal_plan_items")
public class MealPlanItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meal_plan_id", nullable = false)
    private MealPlan mealPlan;

    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;  // 1 = Thứ 2, ..., 7 = Chủ nhật

    @Column(name = "meal_type", nullable = false)
    private String mealType;    // BREAKFAST, LUNCH, SNACK, DINNER

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;      // có thể null

    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(name = "snapshot_calories")
    private Integer snapshotCalories;

    @Column(name = "snapshot_protein", precision = 8, scale = 2)
    private BigDecimal snapshotProtein;

    @Column(name = "snapshot_carb", precision = 8, scale = 2)
    private BigDecimal snapshotCarb;

    @Column(name = "snapshot_fat", precision = 8, scale = 2)
    private BigDecimal snapshotFat;

    @Column(name = "snapshot_servings")
    private Integer snapshotServings;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    // Getter & Setter
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MealPlan getMealPlan() { return mealPlan; }
    public void setMealPlan(MealPlan mealPlan) { this.mealPlan = mealPlan; }

    public Integer getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(Integer dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getMealType() { return mealType; }
    public void setMealType(String mealType) { this.mealType = mealType; }

    public Recipe getRecipe() { return recipe; }
    public void setRecipe(Recipe recipe) { this.recipe = recipe; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Integer getSnapshotCalories() { return snapshotCalories; }
    public void setSnapshotCalories(Integer snapshotCalories) { this.snapshotCalories = snapshotCalories; }

    public BigDecimal getSnapshotProtein() { return snapshotProtein; }
    public void setSnapshotProtein(BigDecimal snapshotProtein) { this.snapshotProtein = snapshotProtein; }

    public BigDecimal getSnapshotCarb() { return snapshotCarb; }
    public void setSnapshotCarb(BigDecimal snapshotCarb) { this.snapshotCarb = snapshotCarb; }

    public BigDecimal getSnapshotFat() { return snapshotFat; }
    public void setSnapshotFat(BigDecimal snapshotFat) { this.snapshotFat = snapshotFat; }

    public Integer getSnapshotServings() { return snapshotServings; }
    public void setSnapshotServings(Integer snapshotServings) { this.snapshotServings = snapshotServings; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}