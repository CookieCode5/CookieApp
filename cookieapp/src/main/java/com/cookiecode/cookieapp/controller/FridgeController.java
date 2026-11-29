package com.cookiecode.cookieapp.controller;

import java.security.Principal;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cookiecode.cookieapp.model.Ingredient;
import com.cookiecode.cookieapp.model.User;
import com.cookiecode.cookieapp.model.Utensil;
import com.cookiecode.cookieapp.model.enums.Aisle;
import com.cookiecode.cookieapp.repository.AllergenRepository;
import com.cookiecode.cookieapp.repository.IngredientRepository;
import com.cookiecode.cookieapp.repository.RecipeRepository;
import com.cookiecode.cookieapp.repository.UserRepository;
import com.cookiecode.cookieapp.repository.UtensilRepository;
import com.cookiecode.cookieapp.service.PantryService;
import com.cookiecode.cookieapp.service.SearchService;

@Controller
@RequestMapping("/fridge")
public class FridgeController {

    private final IngredientRepository ingredientRepo;
    private final UtensilRepository utensilRepo;
    private final AllergenRepository allergenRepo;
    private final UserRepository userRepo;
    private final RecipeRepository recipeRepo;
    private final PantryService pantryService;
    private final SearchService searchService;
    

    public FridgeController(IngredientRepository ingredientRepo, UtensilRepository utensilRepo,
                            AllergenRepository allergenRepo, UserRepository userRepo,
                            RecipeRepository recipeRepo,           
                            PantryService pantryService,
                            SearchService searchService) {
        this.ingredientRepo = ingredientRepo;
        this.utensilRepo = utensilRepo;
        this.allergenRepo = allergenRepo;
        this.userRepo = userRepo;
        this.recipeRepo = recipeRepo;                              
        this.pantryService = pantryService;
        this.searchService = searchService;
    }

    private static final Map<Aisle, String> AISLE_LABELS = Map.of(
            Aisle.GROCERY, "Épicerie & Boulangerie",
            Aisle.FRESH, "Crémerie & Oeufs",
            Aisle.PRODUCE, "Fruits frais",
            Aisle.FROZEN, "Surgelés");

    @GetMapping
    public String show(Model model, Principal principal) {
        User user = userRepo.findByUsername(principal.getName()).orElseThrow();

        Map<Aisle, List<Ingredient>> byAisle = ingredientRepo.findAll().stream()
                .sorted(Comparator.comparing(Ingredient::getName))
                .collect(Collectors.groupingBy(Ingredient::getAisle,
                        () -> new EnumMap<>(Aisle.class), Collectors.toList()));

        Set<Long> checked = pantryService.checkedIngredientIds(user);

        model.addAttribute("ingredientsByAisle", byAisle);
        model.addAttribute("aisleLabels", AISLE_LABELS);
        model.addAttribute("utensils", utensilRepo.findAll());
        model.addAttribute("allergens", allergenRepo.findAll());
        model.addAttribute("checkedIngredients", checked);
        model.addAttribute("checkedUtensils", user.getUtensils().stream()
                .map(Utensil::getId).collect(Collectors.toSet()));
        model.addAttribute("activeCount", checked.size());
        model.addAttribute("results", searchService.search(user, 2).stream().limit(3).toList());        return "fridge";
    }

    @PostMapping
    public String save(@RequestParam(required = false) Set<Long> ingredientIds,
                       @RequestParam(required = false) Set<Long> utensilIds,
                       @RequestParam(defaultValue = "4") int servings,
                       @RequestParam(required = false) Integer maxTime,
                       @RequestParam(defaultValue = "ANY") String diet,
                       @RequestParam(required = false) Set<Long> excludedAllergenIds,
                       Principal principal,
                       RedirectAttributes redirect) {

        User user = userRepo.findByUsername(principal.getName()).orElseThrow();
        pantryService.setFromFridge(user,
                ingredientIds == null ? Set.of() : ingredientIds,
                utensilIds == null ? Set.of() : utensilIds);

        // Mockup: search parameters are received but not used yet
        redirect.addFlashAttribute("message", "Your fridge has been saved.");
        return "redirect:/fridge";
    }
}