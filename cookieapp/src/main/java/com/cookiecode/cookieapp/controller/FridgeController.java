package com.cookiecode.cookieapp.controller;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cookiecode.cookieapp.dto.PublicUser;
import com.cookiecode.cookieapp.model.Ingredient;
import com.cookiecode.cookieapp.model.User;
import com.cookiecode.cookieapp.model.Utensil;
import com.cookiecode.cookieapp.model.enums.Aisle;
import com.cookiecode.cookieapp.model.enums.Category;
import com.cookiecode.cookieapp.repository.AllergenRepository;
import com.cookiecode.cookieapp.repository.IngredientRepository;
import com.cookiecode.cookieapp.repository.RecipeRepository;
import com.cookiecode.cookieapp.repository.UserRepository;
import com.cookiecode.cookieapp.repository.UtensilRepository;
import com.cookiecode.cookieapp.service.PantryService;
import com.cookiecode.cookieapp.service.SearchService;
import com.cookiecode.cookieapp.service.SubscriptionService;

import jakarta.servlet.http.HttpSession;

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
    private final SubscriptionService subscriptionService;
    

    public FridgeController(IngredientRepository ingredientRepo, UtensilRepository utensilRepo,
                            AllergenRepository allergenRepo, UserRepository userRepo,
                            RecipeRepository recipeRepo,           
                            PantryService pantryService,
                            SearchService searchService,
                            SubscriptionService subscriptionService) {
        this.ingredientRepo = ingredientRepo;
        this.utensilRepo = utensilRepo;
        this.allergenRepo = allergenRepo;
        this.userRepo = userRepo;
        this.recipeRepo = recipeRepo;                              
        this.pantryService = pantryService;
        this.searchService = searchService;
        this.subscriptionService = subscriptionService;
    }

    private static final Map<Aisle, String> AISLE_LABELS = Map.of(
            Aisle.GROCERY, "Épicerie & Boulangerie",
            Aisle.FRESH, "Crémerie & Oeufs",
            Aisle.PRODUCE, "Fruits frais",
            Aisle.FROZEN, "Surgelés");

    @GetMapping
    @Transactional(readOnly = true)
    public String show(@RequestParam(defaultValue = "2") int servings,
                        @RequestParam(defaultValue = "30") Integer maxTime,
                        @RequestParam(defaultValue = "ANY") String diet,
                        @RequestParam(required = false) Category category,
                        @RequestParam(required = false) List<Long> excluded,
                        Model model, HttpSession session) {
        User user = currentUser(session);
        Set<Long> excludedIds = excluded == null ? Set.of() : new HashSet<>(excluded);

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
        model.addAttribute("servings", servings);
        model.addAttribute("maxTime", maxTime);
        model.addAttribute("diet", diet);
        model.addAttribute("excludedIds", excludedIds);
        model.addAttribute("categories", Category.values());
        model.addAttribute("categoryLabels", CATEGORY_LABELS);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("results",
                searchService.search(user, servings, maxTime, diet, category, excludedIds)
                                .stream().limit(3).toList());
        return "fridge";
    }

    private static final Map<Category, String> CATEGORY_LABELS = new EnumMap<>(Map.of(
        Category.CAKE,   "Gâteaux",
        Category.TART,   "Tartes",
        Category.COOKIE, "Cookies",
        Category.BREAD,  "Pains",
        Category.PASTRY, "Viennoiseries",
        Category.OTHER,  "Autres"
    ));

        @PostMapping
        public String save(@RequestParam(required = false) Set<Long> ingredientIds,
                        @RequestParam(required = false) Set<Long> utensilIds,
                        @RequestParam(defaultValue = "2") int servings,
                        @RequestParam(required = false) Integer maxTime,
                        @RequestParam(defaultValue = "ANY") String diet,
                        @RequestParam(required = false) Category category,
                        @RequestParam(required = false) Set<Long> excludedAllergenIds,
                        HttpSession session,
                        RedirectAttributes redirect) {

        User user = currentUser(session);

        if (!subscriptionService.checkFridgeSearch(user)) {
                redirect.addFlashAttribute("error",
                        "Vous avez atteint la limite de 3 recherches par jour. Passez Premium pour des recherches illimitées !");
                return "redirect:/offers";
        }

        pantryService.setFromFridge(user,
                ingredientIds == null ? Set.of() : ingredientIds,
                utensilIds == null ? Set.of() : utensilIds);

        redirect.addAttribute("servings", servings);
        if (maxTime != null) redirect.addAttribute("maxTime", maxTime);
        redirect.addAttribute("diet", diet);
        if (category != null) redirect.addAttribute("category", category);
        if (excludedAllergenIds != null && !excludedAllergenIds.isEmpty()) {
                redirect.addAttribute("excluded", excludedAllergenIds.stream()
                        .map(String::valueOf).collect(Collectors.joining(",")));
        }
        return "redirect:/fridge";
        }

        private User currentUser(HttpSession session) {
                PublicUser pu = (PublicUser) session.getAttribute(PublicUser.SESSION_KEY);
                return userRepo.findByUsername(pu.getUsername()).orElseThrow();
        }
}