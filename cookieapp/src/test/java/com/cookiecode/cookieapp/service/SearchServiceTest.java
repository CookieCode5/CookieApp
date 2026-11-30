package com.cookiecode.cookieapp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.cookiecode.cookieapp.dto.FeasibilityResult;
import com.cookiecode.cookieapp.model.Ingredient;
import com.cookiecode.cookieapp.model.PantryItem;
import com.cookiecode.cookieapp.model.Recipe;
import com.cookiecode.cookieapp.model.RecipeIngredient;
import com.cookiecode.cookieapp.model.enums.Unit;

public class SearchServiceTest {

    // The repositories are not used by evaluate(); the price is computed for real
    private final SearchService service = new SearchService(null, null, new PriceService(null));

    private Ingredient ingredient(long id, String name) {
        Ingredient i = new Ingredient();
        i.setId(id);
        i.setName(name);
        return i;
    }

    private RecipeIngredient line(Recipe r, Ingredient ing, double qty, Unit unit, boolean optional) {
        RecipeIngredient ri = new RecipeIngredient();
        ri.setRecipe(r);
        ri.setIngredient(ing);
        ri.setQuantity(qty);
        ri.setUnit(unit);
        ri.setOptional(optional);
        r.getIngredients().add(ri);
        return ri;
    }

    private PantryItem pantryItem(Ingredient ing, Double qty, Unit unit) {
        PantryItem p = new PantryItem();
        p.setIngredient(ing);
        p.setQuantity(qty);
        p.setUnit(unit);
        return p;
    }

    private Recipe recipeWith(Ingredient flour, Ingredient sugar, Ingredient vanilla) {
        Recipe r = new Recipe();
        r.setBaseServings(4);
        line(r, flour, 200, Unit.G, false);
        line(r, sugar, 100, Unit.G, false);
        line(r, vanilla, 1, Unit.TEASPOON, true);   // optional
        return r;
    }

    @Test
    void recipeIs100PercentWhenAllRequiredLinesAreCovered() {
        Ingredient flour = ingredient(1, "Flour"), sugar = ingredient(2, "Sugar"), vanilla = ingredient(3, "Vanilla");
        Recipe r = recipeWith(flour, sugar, vanilla);

        Map<Long, PantryItem> pantry = Map.of(
                1L, pantryItem(flour, null, null),            // empty quantity = yes
                2L, pantryItem(sugar, null, null));

        FeasibilityResult res = service.evaluate(r, pantry, Set.of(), 4);

        assertEquals(1.0, res.score(), 0.001);
        assertTrue(res.missingIngredients().isEmpty());
    }

    @Test
    void oneMissingIngredientLowersScoreAndIsListed() {
        Ingredient flour = ingredient(1, "Flour"), sugar = ingredient(2, "Sugar"), vanilla = ingredient(3, "Vanilla");
        Recipe r = recipeWith(flour, sugar, vanilla);

        Map<Long, PantryItem> pantry = Map.of(1L, pantryItem(flour, null, null));

        FeasibilityResult res = service.evaluate(r, pantry, Set.of(), 4);

        assertEquals(0.5, res.score(), 0.001);
        assertEquals(1, res.missingIngredients().size());
        assertEquals("Sugar", res.missingIngredients().get(0).getName());
    }

    @Test
    void optionalLineIsIgnored() {
        Ingredient flour = ingredient(1, "Flour"), sugar = ingredient(2, "Sugar"), vanilla = ingredient(3, "Vanilla");
        Recipe r = recipeWith(flour, sugar, vanilla);

        Map<Long, PantryItem> pantry = Map.of(
                1L, pantryItem(flour, null, null),
                2L, pantryItem(sugar, null, null));   // no vanilla

        FeasibilityResult res = service.evaluate(r, pantry, Set.of(), 4);

        assertEquals(1.0, res.score(), 0.001);
        assertFalse(res.missingIngredients().stream().anyMatch(i -> i.getName().equals("Vanilla")));
    }

    @Test
    void quantityIsComparedAfterUnitConversion() {
        Ingredient flour = ingredient(1, "Flour"), sugar = ingredient(2, "Sugar"), vanilla = ingredient(3, "Vanilla");
        Recipe r = recipeWith(flour, sugar, vanilla);

        Map<Long, PantryItem> pantry = Map.of(
                1L, pantryItem(flour, 0.5, Unit.KG),      // 500 g >= 200 g -> ok
                2L, pantryItem(sugar, 50.0, Unit.G));     // 50 g < 100 g -> not enough

        FeasibilityResult res = service.evaluate(r, pantry, Set.of(), 4);

        assertEquals(0.5, res.score(), 0.001);
        assertEquals("Sugar", res.missingIngredients().get(0).getName());
    }
}