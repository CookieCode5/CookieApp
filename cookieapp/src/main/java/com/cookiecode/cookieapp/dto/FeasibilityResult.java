package com.cookiecode.cookieapp.dto;

import java.util.List;

import com.cookiecode.cookieapp.model.Ingredient;
import com.cookiecode.cookieapp.model.Recipe;
import com.cookiecode.cookieapp.model.Utensil;

public record FeasibilityResult(
        Recipe recipe,
        double score,                          // 0.0 to 1.0
        List<Ingredient> missingIngredients,
        List<Utensil> missingUtensils) {

    public boolean isComplete() {
        return missingIngredients.isEmpty();
    }

    public int percent() {
        return (int) Math.round(score * 100);
    }
}