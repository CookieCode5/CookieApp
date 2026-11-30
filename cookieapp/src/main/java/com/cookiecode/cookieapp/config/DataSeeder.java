package com.cookiecode.cookieapp.config;

import com.cookiecode.cookieapp.model.*;
import com.cookiecode.cookieapp.repository.*;
import com.cookiecode.cookieapp.model.enums.*;
import com.cookiecode.cookieapp.service.ReviewService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Component
@Profile("!test")
@Order(2)
public class DataSeeder implements CommandLineRunner {

    private final RecipeRepository recipes;
    private final IngredientRepository ingredients;
    private final UtensilRepository utensils;
    private final AllergenRepository allergens;
    private final WorkshopRepository workshops;
    private final UserRepository users;
    private final ReviewService reviewService;
    private final SubscriptionRepository subscriptions;

    private final Map<String, Ingredient> ing = new HashMap<>();
    private final Map<String, Utensil> ut = new HashMap<>();
    private final Map<String, Allergen> al = new HashMap<>();

    public DataSeeder(RecipeRepository recipes, IngredientRepository ingredients,
                      UtensilRepository utensils, AllergenRepository allergens,
                      WorkshopRepository workshops, UserRepository users,
                      SubscriptionRepository subscriptions,
                      ReviewService reviewService) {
        this.recipes = recipes;
        this.ingredients = ingredients;
        this.utensils = utensils;
        this.allergens = allergens;
        this.workshops = workshops;
        this.users = users;
        this.reviewService = reviewService;
        this.subscriptions = subscriptions;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedAllergens();      // before users, which reference allergens
        seedUsers();

        if (recipes.count() > 0) return;   // already seeded
        User author = users.findByEmail("admin@mail.com").orElseThrow();

        seedIngredients();
        seedUtensils();
        seedRecipes(author);
        seedWorkshops(author);
        seedReviews();
    }

    // ================= Allergens =================
    private void seedAllergens() {
        if (allergens.count() > 0) {                       // already in DB: just load them
            for (Allergen a : allergens.findAll()) al.put(a.getName(), a);
            return;
        }
        for (String n : List.of("Gluten", "Lait", "Oeufs", "Fruits à coque", "Soja")) {
            Allergen a = new Allergen();
            a.setName(n);
            al.put(n, allergens.save(a));
        }
    }

    // ================= Ingredients (32) =================
    private void i(String name, Unit u, String price, Aisle aisle, String... allergenNames) {
        Ingredient x = new Ingredient();
        x.setName(name);
        x.setReferenceUnit(u);
        x.setPricePerUnit(new BigDecimal(price));   // price per reference unit
        x.setAisle(aisle);
        for (String a : allergenNames) x.getAllergens().add(al.get(a));
        ing.put(name, ingredients.save(x));
    }

    private void seedIngredients() {
        // GROCERY
        i("Farine",              Unit.G,        "0.0012", Aisle.GROCERY, "Gluten");
        i("Sucre",               Unit.G,        "0.0015", Aisle.GROCERY);
        i("Sucre glace",         Unit.G,        "0.0020", Aisle.GROCERY);
        i("Cassonade",           Unit.G,        "0.0020", Aisle.GROCERY);
        i("Levure chimique",     Unit.G,        "0.0100", Aisle.GROCERY);
        i("Levure de boulanger", Unit.G,        "0.0150", Aisle.GROCERY);
        i("Sel",                 Unit.G,        "0.0008", Aisle.GROCERY);
        i("Chocolat noir",       Unit.G,        "0.0100", Aisle.GROCERY, "Lait", "Soja");
        i("Cacao en poudre",     Unit.G,        "0.0150", Aisle.GROCERY);
        i("Poudre d'amande",     Unit.G,        "0.0120", Aisle.GROCERY, "Fruits à coque");
        i("Noisettes",           Unit.G,        "0.0130", Aisle.GROCERY, "Fruits à coque");
        i("Vanille",             Unit.TEASPOON, "0.60",   Aisle.GROCERY);
        i("Miel",                Unit.G,        "0.0090", Aisle.GROCERY);
        i("Huile de tournesol",  Unit.ML,       "0.0030", Aisle.GROCERY);
        i("Maïzena",             Unit.G,        "0.0030", Aisle.GROCERY);
        i("Gélatine",            Unit.G,        "0.0400", Aisle.GROCERY);
        i("Café",                Unit.ML,       "0.0020", Aisle.GROCERY);
        i("Boudoirs",            Unit.PIECE,    "0.10",   Aisle.GROCERY, "Gluten", "Oeufs");
        // FRESH
        i("Oeufs",               Unit.PIECE,    "0.30",   Aisle.FRESH, "Oeufs");
        i("Beurre",              Unit.G,        "0.0100", Aisle.FRESH, "Lait");
        i("Lait",                Unit.ML,       "0.0012", Aisle.FRESH, "Lait");
        i("Lait végétal",        Unit.ML,       "0.0018", Aisle.FRESH);
        i("Crème liquide",       Unit.ML,       "0.0050", Aisle.FRESH, "Lait");
        i("Mascarpone",          Unit.G,        "0.0100", Aisle.FRESH, "Lait");
        i("Pâte brisée",         Unit.PIECE,    "1.50",   Aisle.FRESH, "Gluten", "Lait");
        // PRODUCE
        i("Citron",              Unit.PIECE,    "0.50",   Aisle.PRODUCE);
        i("Pommes",              Unit.PIECE,    "0.40",   Aisle.PRODUCE);
        i("Bananes",             Unit.PIECE,    "0.30",   Aisle.PRODUCE);
        i("Fraises",             Unit.G,        "0.0080", Aisle.PRODUCE);
        // FROZEN
        i("Framboises surgelées",     Unit.G,     "0.0100", Aisle.FROZEN);
        i("Myrtilles surgelées",      Unit.G,     "0.0110", Aisle.FROZEN);
        i("Pâte feuilletée surgelée", Unit.PIECE, "1.80",   Aisle.FROZEN, "Gluten", "Lait");
    }

    // ================= Utensils (10) =================
    private void seedUtensils() {
        Object[][] data = {
            {"Saladier", true}, {"Fouet", true}, {"Four", true}, {"Moule à gâteau", true},
            {"Moule à tarte", false}, {"Casserole", true}, {"Spatule", true}, {"Robot pâtissier", false},
            {"Poêle à crêpes", true}, {"Moule à madeleines", false}
        };
        for (Object[] d : data) {
            Utensil u = new Utensil();
            u.setName((String) d[0]);
            u.setCommon((Boolean) d[1]);
            ut.put(u.getName(), utensils.save(u));
        }
    }

    // ================= Recipe helpers =================
    private Recipe recipe(User author, String title, String desc, Category category, Difficulty d,
                          int servings, int prep, int cook,
                          boolean vegetarian, boolean vegan, boolean premium) {
        Recipe r = new Recipe();
        r.setAuthor(author);
        r.setTitle(title);
        r.setDescription(desc);
        r.setCategory(category);
        r.setDifficulty(d);
        r.setBaseServings(servings);
        r.setPreparationTime(prep);
        r.setCookingTime(cook);
        r.setVegetarian(vegetarian);
        r.setVegan(vegan);
        r.setPremium(premium);
        r.setAverageRating(0);
        r.setReviewCount(0);
        return r;
    }

    private void step(Recipe r, int order, String title, String text, int min, String tip, boolean parallelizable) {
        Step s = new Step();
        s.setRecipe(r);
        s.setStepOrder(order);
        s.setTitle(title);
        s.setInstruction(text);
        s.setDurationMinutes(min);
        s.setTip(tip);
        s.setParallelizable(parallelizable);
        r.getSteps().add(s);
    }

    private void line(Recipe r, String name, double qty, Unit u, boolean optional) {
        RecipeIngredient ri = new RecipeIngredient();
        ri.setRecipe(r);
        ri.setIngredient(ing.get(name));
        ri.setQuantity(qty);
        ri.setUnit(u);
        ri.setOptional(optional);
        r.getIngredients().add(ri);
    }

    private void uses(Recipe r, String... names) {
        for (String n : names) r.getUtensils().add(ut.get(n));
    }

    // ================= Recipes (11) =================
    // Images live in static/images/recipes; recipes without one show the default card emoji
    private void seedRecipes(User a) {

        // 1. Cake
        Recipe r1 = recipe(a, "Gâteau moelleux au citron", "Le classique du goûter, parfumé au zeste frais.",
                Category.CAKE, Difficulty.EASY, 6, 15, 35, true, false, false);
        r1.setImageUrl("/images/recipes/moist_lemon_cake.jpeg");
        line(r1, "Farine", 250, Unit.G, false);
        line(r1, "Sucre", 150, Unit.G, false);
        line(r1, "Oeufs", 3, Unit.PIECE, false);
        line(r1, "Beurre", 120, Unit.G, false);
        line(r1, "Lait", 100, Unit.ML, false);
        line(r1, "Levure chimique", 10, Unit.G, false);
        line(r1, "Citron", 2, Unit.PIECE, false);
        step(r1, 1, "Préchauffer", "Préchauffez le four à 180 °C, puis beurrez et farinez le moule.", 5, "Fariner le moule évite que le gâteau colle.", true);
        step(r1, 2, "Mélanger", "Fouettez les oeufs et le sucre, puis ajoutez le beurre fondu, le lait et le zeste.", 10, "Zestez les citrons avant de les presser.", false);
        step(r1, 3, "Incorporer", "Ajoutez la farine et la levure tamisées.", 5, "Ne mélangez pas trop la pâte.", false);
        step(r1, 4, "Cuire", "Faites cuire 35 minutes et vérifiez avec la pointe d'un couteau.", 35, "N'ouvrez pas le four avant 25 minutes.", false);
        uses(r1, "Saladier", "Fouet", "Four", "Moule à gâteau");
        recipes.save(r1);

        // 2. Cookies
        Recipe r2 = recipe(a, "Cookies aux pépites de chocolat", "Croustillants dehors, moelleux et fondants dedans.",
                Category.COOKIE, Difficulty.EASY, 12, 15, 12, true, false, false);
        r2.setImageUrl("/images/recipes/chocolate-chip-cookies.jpeg");
        line(r2, "Farine", 250, Unit.G, false);
        line(r2, "Beurre", 125, Unit.G, false);
        line(r2, "Cassonade", 120, Unit.G, false);
        line(r2, "Oeufs", 1, Unit.PIECE, false);
        line(r2, "Chocolat noir", 150, Unit.G, false);
        line(r2, "Levure chimique", 5, Unit.G, false);
        step(r2, 1, "Crémer", "Battez le beurre ramolli avec la cassonade.", 5, "Utilisez du beurre à température ambiante.", false);
        step(r2, 2, "Assembler", "Ajoutez l'oeuf, la farine, puis le chocolat haché.", 5, "Hachez le chocolat en gros morceaux.", false);
        step(r2, 3, "Cuire", "Déposez des boules de pâte espacées sur la plaque et faites cuire 12 minutes à 180 °C.", 12, "Sortez-les dès que les bords dorent.", false);
        uses(r2, "Saladier", "Spatule", "Four");
        recipes.save(r2);

        // 3. Apple tart
        Recipe r3 = recipe(a, "Tarte aux pommes", "Tarte rustique aux pommes finement tranchées.",
                Category.TART, Difficulty.MEDIUM, 8, 20, 35, true, false, false);
        r3.setImageUrl("/images/recipes/applepie.jpeg");
        line(r3, "Pâte brisée", 1, Unit.PIECE, false);
        line(r3, "Pommes", 5, Unit.PIECE, false);
        line(r3, "Sucre", 60, Unit.G, false);
        line(r3, "Beurre", 30, Unit.G, false);
        line(r3, "Vanille", 1, Unit.TEASPOON, true);
        step(r3, 1, "Foncer le moule", "Étalez la pâte dans le moule et piquez-la à la fourchette.", 5, "Piquer la pâte évite les bulles d'air.", false);
        step(r3, 2, "Disposer", "Répartissez les fines tranches de pommes sur la pâte.", 10, "Gardez des tranches fines et régulières.", true);
        step(r3, 3, "Cuire", "Faites cuire 35 minutes à 180 °C avec des noisettes de beurre et du sucre.", 35, "Saupoudrez de sucre en fin de cuisson pour caraméliser le dessus.", false);
        uses(r3, "Moule à tarte", "Four");
        recipes.save(r3);

        // 4. Strawberry tart
        Recipe r4 = recipe(a, "Tarte fraises-mascarpone", "Crème légère et fraises fraîches.",
                Category.TART, Difficulty.MEDIUM, 8, 40, 25, true, false, false);
        r4.setImageUrl("/images/recipes/strawberry_mascarpone_tart.jpeg");
        line(r4, "Pâte brisée", 1, Unit.PIECE, false);
        line(r4, "Mascarpone", 250, Unit.G, false);
        line(r4, "Fraises", 400, Unit.G, false);
        line(r4, "Sucre glace", 50, Unit.G, false);
        line(r4, "Vanille", 1, Unit.TEASPOON, true);
        step(r4, 1, "Cuire à blanc", "Faites cuire 20 minutes à 180 °C avec des billes de cuisson.", 20, "Lestez la pâte pour qu'elle ne gonfle pas.", false);
        step(r4, 2, "Préparer la crème", "Fouettez le mascarpone, le sucre glace et la vanille.", 10, "Gardez le mascarpone bien froid.", true);
        step(r4, 3, "Assembler", "Garnissez le fond de tarte de crème, puis couvrez de fraises.", 10, "Servez frais.", false);
        uses(r4, "Moule à tarte", "Four", "Fouet");
        recipes.save(r4);

        // 5. Brownie
        Recipe r5 = recipe(a, "Brownie fondant", "Un goût de chocolat intense.",
                Category.CAKE, Difficulty.EASY, 9, 15, 25, true, false, false);
        r5.setImageUrl("/images/recipes/brownie-vegan.jpeg");
        line(r5, "Chocolat noir", 200, Unit.G, false);
        line(r5, "Beurre", 150, Unit.G, false);
        line(r5, "Sucre", 150, Unit.G, false);
        line(r5, "Oeufs", 3, Unit.PIECE, false);
        line(r5, "Farine", 80, Unit.G, false);
        line(r5, "Noisettes", 50, Unit.G, true);
        step(r5, 1, "Faire fondre", "Faites fondre le chocolat et le beurre au bain-marie.", 8, "Chauffez à feu doux pour ne pas brûler le chocolat.", false);
        step(r5, 2, "Mélanger", "Ajoutez les oeufs, le sucre, puis la farine.", 7, "Ne battez pas trop la pâte.", false);
        step(r5, 3, "Cuire", "Faites cuire 25 minutes à 180 °C.", 25, "Le centre doit rester légèrement tremblant.", false);
        uses(r5, "Casserole", "Saladier", "Moule à gâteau", "Four");
        recipes.save(r5);

        // 6. Vegan banana bread
        Recipe r6 = recipe(a, "Banana bread vegan", "Sans oeufs et sans produits laitiers.",
                Category.CAKE, Difficulty.EASY, 6, 10, 40, true, true, false);
        r6.setImageUrl("/images/recipes/banana_bread.jpeg");
        line(r6, "Bananes", 3, Unit.PIECE, false);
        line(r6, "Farine", 200, Unit.G, false);
        line(r6, "Sucre", 80, Unit.G, false);
        line(r6, "Huile de tournesol", 60, Unit.ML, false);
        line(r6, "Lait végétal", 80, Unit.ML, false);
        line(r6, "Levure chimique", 8, Unit.G, false);
        step(r6, 1, "Écraser", "Écrasez les bananes à la fourchette.", 5, "Plus les bananes sont mûres, plus le gâteau est sucré.", false);
        step(r6, 2, "Mélanger", "Ajoutez l'huile, le lait végétal, le sucre, la farine et la levure.", 5, "Mélangez juste assez pour combiner.", false);
        step(r6, 3, "Cuire", "Faites cuire 40 minutes à 180 °C.", 40, "Couvrez de papier aluminium si le dessus brunit trop vite.", false);
        uses(r6, "Saladier", "Moule à gâteau", "Four");
        recipes.save(r6);

        // 7. Croissants (premium)
        Recipe r7 = recipe(a, "Croissants au beurre", "Viennoiserie feuilletée façon boulangerie.",
                Category.PASTRY, Difficulty.HARD, 8, 90, 20, true, false, true);
        r7.setImageUrl("/images/recipes/butter_croissant.jpeg");
        line(r7, "Farine", 500, Unit.G, false);
        line(r7, "Sucre", 60, Unit.G, false);
        line(r7, "Sel", 10, Unit.G, false);
        line(r7, "Levure de boulanger", 10, Unit.G, false);
        line(r7, "Lait", 250, Unit.ML, false);
        line(r7, "Beurre", 280, Unit.G, false);
        line(r7, "Oeufs", 1, Unit.PIECE, false);
        step(r7, 1, "Préparer la détrempe", "Pétrissez la farine, le sucre, le sel, la levure et le lait, puis laissez reposer au frais.", 30, "Laissez reposer 1 heure au réfrigérateur.", true);
        step(r7, 2, "Tourer", "Enfermez le beurre dans la pâte et effectuez 3 tours simples.", 40, "Le beurre et la pâte doivent être à la même température.", false);
        step(r7, 3, "Façonner", "Découpez des triangles et roulez-les.", 20, "Roulez sans trop serrer.", false);
        step(r7, 4, "Pousser et cuire", "Dorez à l'oeuf, laissez pousser 2 heures, puis faites cuire 20 minutes à 190 °C.", 20, "Les croissants doivent doubler de volume.", false);
        uses(r7, "Robot pâtissier", "Four", "Saladier");
        recipes.save(r7);

        // 8. Raspberry bavarois (gelatin -> not vegetarian)
        Recipe r8 = recipe(a, "Bavarois à la framboise", "Dessert frais, léger et acidulé.",
                Category.OTHER, Difficulty.MEDIUM, 8, 40, 0, false, false, false);
        r8.setImageUrl("/images/recipes/raspberry_bavarian_cake.jpeg");
        line(r8, "Framboises surgelées", 300, Unit.G, false);
        line(r8, "Crème liquide", 300, Unit.ML, false);
        line(r8, "Sucre", 80, Unit.G, false);
        line(r8, "Gélatine", 8, Unit.G, false);
        line(r8, "Oeufs", 2, Unit.PIECE, false);
        line(r8, "Citron", 1, Unit.PIECE, true);
        step(r8, 1, "Préparer le coulis", "Mixez les framboises avec le sucre, puis filtrez.", 10, "Filtrez pour retirer les pépins.", true);
        step(r8, 2, "Ajouter la gélatine", "Faites ramollir la gélatine et dissolvez-la dans le coulis tiède.", 10, "Ne faites jamais bouillir le mélange.", false);
        step(r8, 3, "Incorporer la crème", "Montez la crème en chantilly et incorporez-la délicatement.", 10, "La crème doit être très froide.", false);
        step(r8, 4, "Laisser prendre", "Versez dans le moule et placez 4 heures au réfrigérateur.", 240, "Préparez-le la veille.", false);
        uses(r8, "Casserole", "Fouet", "Saladier", "Moule à gâteau");
        recipes.save(r8);

        // Recipes 9-11 come after the others: seedWorkshops picks recipes 4 and 7 by position

        // 9. Tiramisu (steps 1 and 2 are parallelizable: a group really saves time)
        Recipe r9 = recipe(a, "Tiramisu", "Le grand classique italien : mascarpone, café et cacao.",
                Category.OTHER, Difficulty.MEDIUM, 6, 30, 0, true, false, false);
        r9.setImageUrl("/images/recipes/tiramisu.jpeg");
        line(r9, "Mascarpone", 250, Unit.G, false);
        line(r9, "Oeufs", 3, Unit.PIECE, false);
        line(r9, "Sucre", 80, Unit.G, false);
        line(r9, "Boudoirs", 24, Unit.PIECE, false);
        line(r9, "Café", 300, Unit.ML, false);
        line(r9, "Cacao en poudre", 15, Unit.G, false);
        step(r9, 1, "Préparer le café", "Préparez le café et laissez-le refroidir.", 10, "Un café chaud fait se déliter les boudoirs.", true);
        step(r9, 2, "Préparer la crème", "Fouettez les jaunes avec le sucre, ajoutez le mascarpone, puis incorporez les blancs montés en neige.", 15, "Montez les blancs en neige très ferme.", true);
        step(r9, 3, "Monter les couches", "Trempez les boudoirs dans le café et alternez avec la crème.", 10, "Trempez rapidement : une seconde par côté.", false);
        step(r9, 4, "Réfrigérer", "Placez 6 heures au frais, puis saupoudrez de cacao avant de servir.", 360, "Encore meilleur le lendemain.", false);
        uses(r9, "Saladier", "Fouet", "Spatule");
        recipes.save(r9);

        // 10. Crepes
        Recipe r10 = recipe(a, "Crêpes maison", "Une pâte légère, prête en dix minutes.",
                Category.OTHER, Difficulty.EASY, 4, 10, 20, true, false, false);
        r10.setImageUrl("/images/recipes/crepe-housemade.jpeg");
        line(r10, "Farine", 250, Unit.G, false);
        line(r10, "Oeufs", 4, Unit.PIECE, false);
        line(r10, "Lait", 500, Unit.ML, false);
        line(r10, "Beurre", 50, Unit.G, false);
        line(r10, "Sucre", 30, Unit.G, false);
        line(r10, "Sel", 2, Unit.G, false);
        step(r10, 1, "Préparer la pâte", "Fouettez la farine, les oeufs et le sel, puis ajoutez le lait peu à peu.", 10, "Versez le lait doucement pour éviter les grumeaux.", false);
        step(r10, 2, "Laisser reposer", "Incorporez le beurre fondu et laissez reposer la pâte.", 30, "Le repos rend les crêpes plus moelleuses.", false);
        step(r10, 3, "Cuire", "Faites cuire chaque crêpe 1 minute par face dans une poêle chaude beurrée.", 20, "La première crêpe sert toujours de test.", false);
        uses(r10, "Saladier", "Fouet", "Poêle à crêpes");
        recipes.save(r10);

        // 11. Madeleines
        Recipe r11 = recipe(a, "Madeleines au citron", "Petits gâteaux bombés au beurre et au zeste de citron.",
                Category.CAKE, Difficulty.MEDIUM, 20, 15, 10, true, false, false);
        r11.setImageUrl("/images/recipes/madeleine.jpeg");
        line(r11, "Farine", 125, Unit.G, false);
        line(r11, "Sucre", 100, Unit.G, false);
        line(r11, "Oeufs", 3, Unit.PIECE, false);
        line(r11, "Beurre", 100, Unit.G, false);
        line(r11, "Levure chimique", 5, Unit.G, false);
        line(r11, "Citron", 1, Unit.PIECE, false);
        line(r11, "Miel", 20, Unit.G, true);
        step(r11, 1, "Préparer la pâte", "Fouettez les oeufs et le sucre, puis ajoutez la farine, la levure, le beurre fondu et le zeste.", 10, "Ne mélangez pas trop.", false);
        step(r11, 2, "Laisser reposer", "Placez la pâte 1 heure au réfrigérateur.", 60, "Le choc thermique donne la fameuse bosse.", false);
        step(r11, 3, "Cuire", "Remplissez les moules beurrés et faites cuire 10 minutes à 200 °C.", 10, "Remplissez les moules aux trois quarts seulement.", false);
        uses(r11, "Saladier", "Fouet", "Moule à madeleines", "Four");
        recipes.save(r11);
    }

    // ================= Workshops (2) =================
    private void seedWorkshops(User organizer) {
        List<Recipe> all = recipes.findAll();
        workshops.save(workshop(organizer, all.get(6), "Croissants à plusieurs"));
        workshops.save(workshop(organizer, all.get(3), "Tarte aux fraises entre amis"));
    }

    // ================= Reviews (fill the "top of the week" of the home page) =================
    // Through ReviewService.rate so averageRating and reviewCount are recomputed
    private void seedReviews() {
        Long premium = users.findByEmail("premium@mail.com").orElseThrow().getId();
        Long admin = users.findByEmail("admin@mail.com").orElseThrow().getId();
        List<Recipe> all = recipes.findAll();

        reviewService.rate(premium, all.get(0).getId(), 5, "Moelleux et bien citronné, un délice.");
        reviewService.rate(admin, all.get(0).getId(), 4, "Très bon, un peu sucré à mon goût.");
        reviewService.rate(premium, all.get(1).getId(), 4, "Simple et efficace.");
        reviewService.rate(admin, all.get(1).getId(), 3, "Correct, j'ajouterais plus de pépites.");
        reviewService.rate(premium, all.get(2).getId(), 5, "Toute la famille a adoré !");
        reviewService.rate(admin, all.get(2).getId(), 5, "Parfait, je la refais ce week-end.");
        reviewService.rate(premium, all.get(4).getId(), 3, "Bonne base, cuisson un peu longue.");
        reviewService.rate(admin, all.get(5).getId(), 4, "Recette claire, résultat réussi.");
        reviewService.rate(premium, all.get(8).getId(), 5, "Le meilleur tiramisu que j'ai fait.");
        reviewService.rate(admin, all.get(8).getId(), 4, "Bien crémeux, à préparer la veille.");
    }

    private Workshop workshop(User organizer, Recipe recipe, String title) {
        Workshop w = new Workshop();
        w.setOrganizer(organizer);
        w.setRecipe(recipe);
        w.setTitle(title);
        return w;
    }

    private void seedUsers() {
        if (users.count() > 0) return;

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        createAccount("free@mail.com", "FreeUser", encoder.encode("FreePassword"),
                Role.USER, SubscriptionType.FREE, Set.of("Gluten"));

        createAccount("premium@mail.com", "PremiumUser", encoder.encode("PremiumPassword"),
                Role.USER, SubscriptionType.PREMIUM, Set.of("Lait"));

        createAccount("admin@mail.com", "AdminUser", encoder.encode("AdminPassword"),
                Role.ADMIN, SubscriptionType.PREMIUM, Set.of());
    }

    private void createAccount(String email, String username, String password_hash, Role role,
                               SubscriptionType subType, Set<String> allergies) {

        User u = new User();
        u.setEmail(email);
        u.setUsername(username);
        u.setPassword_hash(password_hash);
        u.setRole(role);

        for (String name : allergies) {
            Allergen allergen = al.get(name);
            if (allergen != null) {
                u.getAllergies().add(allergen);
            }
        }

        User saved_users = users.save(u);

        Subscription sub = new Subscription();
        sub.setUser(saved_users);
        sub.setSubType(subType);
        sub.setStart_date(LocalDate.now());
        subscriptions.save(sub);
    }
}