package com.cookiecode.cookieapp.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.cookiecode.cookieapp.model.Ingredient;
import com.cookiecode.cookieapp.model.Recipe;
import com.cookiecode.cookieapp.model.Utensil;

public record FeasibilityResult(
        Recipe recipe,
        double score,                          // 0.0 to 1.0
        List<Ingredient> missingIngredients,
        List<Utensil> missingUtensils,
        BigDecimal complementCost,
        BigDecimal perPerson) {

    public boolean isComplete() {
        return missingIngredients.isEmpty();
    }

    public int percent() {
        return (int) Math.round(score * 100);
    }

    /** Text shown on the card. */
    public String badge() {
        int n = missingIngredients.size();
        if (n == 0) return "100 % de vos ingrédients";
        return "Manque " + n + " ingrédient" + (n > 1 ? "s" : "");
    }

    public BigDecimal roundedCost() {
        return complementCost.setScale(2, RoundingMode.HALF_UP);
    }
}