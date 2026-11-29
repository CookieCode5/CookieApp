package com.cookiecode.cookieapp.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cookiecode.cookieapp.dto.FeasibilityResult;
import com.cookiecode.cookieapp.model.Ingredient;
import com.cookiecode.cookieapp.model.PantryItem;
import com.cookiecode.cookieapp.model.Recipe;
import com.cookiecode.cookieapp.model.RecipeIngredient;
import com.cookiecode.cookieapp.model.User;
import com.cookiecode.cookieapp.model.Utensil;
import com.cookiecode.cookieapp.model.enums.Category;
import com.cookiecode.cookieapp.model.enums.Unit;
import com.cookiecode.cookieapp.repository.PantryItemRepository;
import com.cookiecode.cookieapp.repository.RecipeRepository;

@Service
public class SearchService {

    private final RecipeRepository recipeRepo;
    private final PantryItemRepository pantryRepo;

    public SearchService(RecipeRepository recipeRepo, PantryItemRepository pantryRepo) {
        this.recipeRepo = recipeRepo;
        this.pantryRepo = pantryRepo;
    }

    /** All recipes ranked by score (best first). */
    @Transactional(readOnly = true)
    public List<FeasibilityResult> search(User user, int servings, Integer maxTime,
                                        String diet, Category category, Set<Long> excludedAllergenIds) {

        boolean vegan = "VEGAN".equals(diet);
        boolean vegetarian = vegan || "VEGETARIAN".equals(diet);
        Set<Long> excluded = excludedAllergenIds == null ? Set.of() : excludedAllergenIds;

        Map<Long, PantryItem> pantry = pantryRepo.findByUser(user).stream()
                .collect(Collectors.toMap(p -> p.getIngredient().getId(), p -> p, (a, b) -> a));

       return recipeRepo.findCandidates(maxTime, vegetarian, vegan).stream()
            // 1. drop recipes touching an excluded allergen
            .filter(r -> r.allergens().stream().noneMatch(a -> excluded.contains(a.getId())))
            // 1b. category filter (null = all categories)
            .filter(r -> category == null || r.getCategory() == category)
            // 2. evaluate
            .map(r -> evaluate(r, pantry, user.getUtensils(), servings))
            // 3. keep score >= 0.7 and no missing non-common utensil
            .filter(res -> res.score() >= 0.7)
            .filter(res -> res.missingUtensils().stream().allMatch(Utensil::isCommon))
            // 4. best score first, then cheapest complement
            .sorted(Comparator.comparingDouble(FeasibilityResult::score).reversed()
                    .thenComparing(FeasibilityResult::complementCost))
            .toList();
    }

    /** Computes the feasibility of one recipe. Visible for tests. */
    public FeasibilityResult evaluate(Recipe recipe, Map<Long, PantryItem> pantry,
                                    Set<Utensil> userUtensils, int servings) {
        List<Ingredient> missing = new ArrayList<>();
        BigDecimal cost = BigDecimal.ZERO;
        int required = 0;
        int covered = 0;

        for (RecipeIngredient line : recipe.getIngredients()) {
            if (line.isOptional()) continue;
            required++;
            if (isCovered(line, pantry.get(line.getIngredient().getId()), servings)) {
                covered++;
            } else {
                missing.add(line.getIngredient());
                cost = cost.add(costOf(line, servings));
            }
        }

        List<Utensil> missingUtensils = recipe.getUtensils().stream()
                .filter(u -> !userUtensils.contains(u))
                .toList();

        double score = required == 0 ? 1.0 : (double) covered / required;
        return new FeasibilityResult(recipe, score, missing, missingUtensils, cost);
    }

    private BigDecimal costOf(RecipeIngredient line, int servings) {
        Ingredient ing = line.getIngredient();
        if (ing.getPricePerUnit() == null) return BigDecimal.ZERO;

        double qty = line.quantityFor(servings);
        Unit ref = ing.getReferenceUnit();
        Unit unit = line.getUnit();

        double inRefUnit = (ref != null && unit != null && family(ref) == family(unit))
                ? unit.toBase(qty) / ref.toBase(1)
                : qty;                                 // not comparable: use the raw quantity
        return ing.getPricePerUnit().multiply(BigDecimal.valueOf(inRefUnit));
    }

    private boolean isCovered(RecipeIngredient line, PantryItem item, int servings) {
        if (item == null) return false;
        if (item.getQuantity() == null) return true;           // empty quantity = "I have it"

        Unit have = item.getUnit();
        Unit need = line.getUnit();
        if (have == null || need == null || family(have) != family(need)) {
            return true;                                        // not comparable: trust the user
        }
        double needed = need.toBase(line.quantityFor(servings));
        double owned = have.toBase(item.getQuantity());
        return owned >= needed;
    }

    // 0 = mass, 1 = volume, 2 = pieces
    private int family(Unit u) {
        return switch (u) {
            case G, KG -> 0;
            case ML, CL, L, TEASPOON, TABLESPOON -> 1;
            case PIECE -> 2;
        };
    }
}