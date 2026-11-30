# Cookie App — Diagrammes UML

| N° | Diagramme | Type |
| --- | --- | --- |
| 1 | Entités JPA et base de données | Classes |
| 2 | Services et DTO | Classes |
| 3 | Architecture MVC (controllers → services → repositories) | Classes |
| 4 | Inscription | Séquence |
| 5 | Connexion et page protégée | Séquence |
| 6 | Créer une recette (1-N et N-N) | Séquence |
| 7 | Frigo Magique | Séquence |
| 8 | Noter et commenter une recette | Séquence |
| 9 | Rejoindre un atelier par son lien d'invitation | Séquence |
| 10 | API REST depuis Bruno | Séquence |

## Notation

| Élément | Signification |
| --- | --- |
| `«Entity»` | Classe annotée `@Entity`, donc une table en base (nom de table = nom de classe en snake_case, sauf `User` → table `users`) |
| `«enumeration»` | Enum Java, stockée en `VARCHAR` via `@Enumerated(EnumType.STRING)` |
| `«PK»` / `«FK»` / `«UK»` | Clé primaire / clé étrangère / contrainte d'unicité |
| `«Role»`, `«Unit»`… sur une colonne | La colonne prend les valeurs de cette énumération |
| Losange plein (composition) | Les lignes filles sont supprimées avec le parent (`cascade = ALL, orphanRemoval = true`) |
| Libellé sur un lien | Nom de l'attribut Java de la relation (`author`, `favorites`…) |

## 1. Diagramme de classes des entités

```mermaid
---
config:
  layout: elk
---
classDiagram
direction TB

class User {
  <<Entity>>
  id : BIGINT «PK»
  username : VARCHAR «UK»
  email : VARCHAR «UK»
  password_hash : VARCHAR
  role : VARCHAR «Role»
  registration_date : DATE
}
class Subscription {
  <<Entity>>
  id : BIGINT «PK»
  user_id : BIGINT «FK» «UK»
  sub_type : VARCHAR «SubscriptionType»
  start_date : DATE
  end_date : DATE
  daily_searches : INT
  last_search_date : DATE
  +isActive() boolean
  +canStartSearch() boolean
}
class Recipe {
  <<Entity>>
  id : BIGINT «PK»
  author_id : BIGINT «FK»
  title : VARCHAR
  description : TEXT
  image_url : VARCHAR
  base_servings : INT
  preparation_time : INT
  cooking_time : INT
  difficulty : VARCHAR «Difficulty»
  category : VARCHAR «Category»
  vegetarian : BOOLEAN
  vegan : BOOLEAN
  premium : BOOLEAN
  average_rating : DOUBLE
  review_count : INT
  created_at : TIMESTAMP
  +totalTime() int
  +allergens() Set~Allergen~
}
class Step {
  <<Entity>>
  id : BIGINT «PK»
  recipe_id : BIGINT «FK»
  step_order : INT
  title : VARCHAR
  instruction : TEXT
  duration_minutes : INT
  tip : VARCHAR
  parallelizable : BOOLEAN
}
class Ingredient {
  <<Entity>>
  id : BIGINT «PK»
  name : VARCHAR
  reference_unit : VARCHAR «Unit»
  price_per_unit : DECIMAL
  aisle : VARCHAR «Aisle»
}
class RecipeIngredient {
  <<Entity>>
  id : BIGINT «PK»
  recipe_id : BIGINT «FK»
  ingredient_id : BIGINT «FK»
  quantity : DOUBLE
  unit : VARCHAR «Unit»
  note : VARCHAR
  optional : BOOLEAN
  +quantityFor(int servings) double
}
class PantryItem {
  <<Entity>>
  id : BIGINT «PK»
  user_id : BIGINT «FK»
  ingredient_id : BIGINT «FK»
  quantity : DOUBLE
  unit : VARCHAR «Unit»
  expiration_date : DATE
}
class Utensil {
  <<Entity>>
  id : BIGINT «PK»
  name : VARCHAR «UK»
  common : BOOLEAN
}
class Allergen {
  <<Entity>>
  id : BIGINT «PK»
  name : VARCHAR «UK»
}
class Review {
  <<Entity>>
  id : BIGINT «PK»
  recipe_id : BIGINT «FK»
  user_id : BIGINT «FK»
  rating : INT
  comment : TEXT
  created_at : TIMESTAMP
}
class Workshop {
  <<Entity>>
  id : BIGINT «PK»
  recipe_id : BIGINT «FK»
  organizer_id : BIGINT «FK»
  title : VARCHAR
  created_at : TIMESTAMP
  invite_code : VARCHAR «UK»
  +team() List~User~
  +maxTeamSize() int
  +isFull() boolean
}

%% ===== 1-1 =====
User "1" -- "1" Subscription : subscription

%% ===== 1-N =====
User "1" -- "0..*" Recipe : author
Recipe "1" *-- "1..*" Step : steps
Recipe "1" *-- "1..*" RecipeIngredient : ingredients
Ingredient "1" -- "0..*" RecipeIngredient : ingredient
User "1" *-- "0..*" PantryItem : pantry
Ingredient "1" -- "0..*" PantryItem : ingredient
Recipe "1" *-- "0..*" Review : reviews
User "1" -- "0..*" Review : author
Recipe "1" -- "0..*" Workshop : recipe
User "1" -- "0..*" Workshop : organizer

%% ===== N-N =====
Recipe "0..*" -- "0..*" Utensil : utensils
User "0..*" -- "0..*" Utensil : utensils
User "0..*" -- "0..*" Allergen : allergies
Ingredient "0..*" -- "0..*" Allergen : allergens
User "0..*" -- "0..*" Recipe : favorites
Workshop "0..*" -- "0..*" User : participants

%% ===== Énumérations (colonnes VARCHAR, @Enumerated STRING) =====
class Role {
  <<enumeration>>
  USER
  ADMIN
}
class SubscriptionType {
  <<enumeration>>
  FREE
  PREMIUM
}
class Difficulty {
  <<enumeration>>
  EASY
  MEDIUM
  HARD
}
class Category {
  <<enumeration>>
  CAKE
  TART
  COOKIE
  BREAD
  PASTRY
  OTHER
}
class Unit {
  <<enumeration>>
  G
  KG
  ML
  CL
  L
  PIECE
  TEASPOON
  TABLESPOON
  +toBase(double quantity) double
}
class Aisle {
  <<enumeration>>
  FRESH
  GROCERY
  PRODUCE
  FROZEN
}
```

### Méthodes métier des entités

| Méthode | Classe | Rôle |
| --- | --- | --- |
| `isActive()` | Subscription | Vrai entre `start_date` et `end_date` (ou sans `end_date` pour `FREE`). |
| `canStartSearch()` | Subscription | Premium actif → toujours ; `FREE` → moins de 3 recherches Frigo aujourd'hui (`daily_searches`, remis à 0 quand `last_search_date` change). |
| `totalTime()` | Recipe | `preparation_time + cooking_time`, calculé pour ne jamais être incohérent. |
| `allergens()` | Recipe | Union des allergènes des ingrédients de la recette, pour avertir et filtrer. |
| `quantityFor(servings)` | RecipeIngredient | `quantity × servings / recipe.base_servings` : ajustement des portions. |
| `team()`, `isFull()` | Workshop | Organisateur + participants ; complet quand l'équipe a autant de membres que la recette a d'étapes. |
| `toBase(quantity)` | Unit | Convertit en unité de base (g, ml ou pièce) : KG ×1000, CL ×10, L ×1000, TEASPOON = 5 ml, TABLESPOON = 15 ml. Sert au calcul du prix. |

### Relations et côté propriétaire

| Type | Relation (attribut Java) | Clé étrangère ou table de jointure | Associer / dissocier depuis |
| --- | --- | --- | --- |
| 1-1 | User ↔ Subscription (`subscription`) | `subscription.user_id` (unique) | Page Offres : passer Premium |
| 1-N | User → Recipe (`author`) | `recipe.author_id` | Création de recette (auteur = connecté) |
| 1-N | Recipe → Step (`steps`) | `step.recipe_id` | Formulaire recette : ajouter / supprimer une étape |
| 1-N | Recipe → RecipeIngredient → Ingredient | `recipe_ingredient.recipe_id`, `.ingredient_id` | Formulaire recette : lignes d'ingrédients |
| 1-N | User → PantryItem → Ingredient (`pantry`) | `pantry_item.user_id`, `.ingredient_id` | Frigo Magique / Mon garde-manger |
| 1-N | Recipe → Review, User → Review | `review.recipe_id`, `review.user_id` | Fiche recette : noter, commenter |
| 1-N | Recipe → Workshop, User → Workshop (`organizer`) | `workshop.recipe_id`, `.organizer_id` | Création d'atelier : choisir la recette |
| N-N | Recipe ↔ Utensil (`utensils`) | `recipe_utensil` | Formulaire recette : cocher les ustensiles |
| N-N | User ↔ Utensil (`utensils`) | `user_utensil` | Mon espace : mes équipements |
| N-N | User ↔ Allergen (`allergies`) | `user_allergen` | Mon espace : mes allergies |
| N-N | Ingredient ↔ Allergen (`allergens`) | `ingredient_allergen` | Admin : fiche ingrédient |
| N-N | User ↔ Recipe (`favorites`) | `favorites` | Bouton cœur |
| N-N | Workshop ↔ User (`participants`) | `workshop_participant` | Rejoindre par le lien d'invitation / quitter l'équipe |

`RecipeIngredient` et `PantryItem` relient deux entités comme un N-N mais portent des données (quantité, unité) : ce sont des entités avec deux `@ManyToOne`, pas des `@ManyToMany`. Pour la grille, les vrais `@ManyToMany` sont les six de la fin du tableau.

## 2. Diagramme de classes des services et DTO

```mermaid
classDiagram
    direction LR

    class UserService {
        +register(RegisterDTO) User
        +authenticate(String email, String password) User
        +toPublicUser(User) PublicUser
        +findById(Long) User
        +updateAllergies(User, Set~Long~ allergenIds)
        +updateUtensils(User, Set~Long~ utensilIds)
        +toggleFavorite(User, Long recipeId) boolean
        +isFavorite(User, Long recipeId) boolean
        +favoriteRecipes(User) List~Recipe~
        +myRecipes(User) List~Recipe~
    }
    class SubscriptionService {
        +createFree(User) Subscription
        +isPremium(User) boolean
        +upgradeToPremium(User, int months) Subscription
        +canView(User, Recipe) boolean
        +checkFridgeSearch(User) boolean
    }
    class RecipeService {
        +latest(int n, String filter) List~Recipe~
        +search(String q, Category, Boolean vegetarian, Integer maxTime, String sort) List~Recipe~
        +findById(Long) Recipe
        +saveForm(RecipeForm, User author, String imageUrl) Recipe
        +toForm(Recipe) RecipeForm
        +canEdit(Recipe, PublicUser) boolean
        +createFromDto(RecipeDTO) Recipe
        +updateFromDto(Long, RecipeDTO) Recipe
        +deleteById(Long)
    }
    class ReviewService {
        +rate(Long userId, Long recipeId, int rating, String comment) Review
        +delete(Long reviewId, PublicUser)
        +refreshAverage(Recipe)
        +forRecipe(Long recipeId) List~Review~
        +starDistribution(Long recipeId) Map~Integer, Long~
        +topOfTheWeek(int n) List~Recipe~
    }
    class PantryService {
        +setFromFridge(User, Set~Long~ ingredientIds, Set~Long~ utensilIds)
        +checkedIngredientIds(User) Set~Long~
        +myPantry(User) List~PantryItem~
        +addItem(User, Long ingredientId, Double quantity, LocalDate expirationDate) PantryItem
        +removeItem(Long itemId, User)
    }
    class SearchService {
        +search(User, int servings, Integer maxTime, String diet, Category, Set~Long~ excludedAllergenIds) List~FeasibilityResult~
        +evaluate(Recipe, Map pantry, Set~Utensil~, int servings) FeasibilityResult
    }
    class PriceService {
        +recipeCost(Recipe, int servings) BigDecimal
        +costPerServing(Recipe) BigDecimal
        +costPerServing(Recipe, int servings) BigDecimal
        +missingCost(Recipe, int servings, Long userId) BigDecimal
        +missingCost(Recipe, Map pantry, int servings) BigDecimal
        +costOfLines(List~RecipeIngredient~, int servings) BigDecimal
    }
    class WorkshopService {
        +create(WorkshopForm, Long organizerId) Workshop
        +mine(Long userId) List~Workshop~
        +getForMember(Long workshopId, Long userId) Workshop
        +join(String inviteCode, Long userId) Workshop
        +leave(Long workshopId, Long userId)
        +delete(Long workshopId, Long userId)
        +plan(Workshop) CookingPlan
    }
    class ProfileService {
        +publicProfile(Long userId) PublicProfile
    }
    class FileStorageService {
        +store(MultipartFile) String
    }

    class RegisterDTO {
        String username
        String email
        String password
        String confirmPassword
    }
    class PublicUser {
        Long id
        String username
        String email
        boolean premium
        boolean admin
    }
    class RecipeForm {
        String title
        String description
        Category category
        Difficulty difficulty
        int baseServings
        int preparationTime
        int cookingTime
        boolean vegetarian
        boolean vegan
        boolean premium
        MultipartFile imageFile
        List~IngredientLineForm~ ingredients
        List~StepForm~ steps
        Set~Long~ utensilIds
    }
    class RecipeDTO {
        Long id
        String title
        String description
        Long authorId
        Category category
        Difficulty difficulty
        List~IngredientLineForm~ ingredients
        List~StepForm~ steps
        Set~Long~ utensilIds
    }
    class FeasibilityResult {
        <<record>>
        Recipe recipe
        double score
        List~Ingredient~ missingIngredients
        List~Utensil~ missingUtensils
        BigDecimal complementCost
    }
    class CookingPlan {
        <<record>>
        List~CookTasks~ cooks
        int soloMinutes
        int groupMinutes
    }
    class PublicProfile {
        <<record>>
        Long id
        String username
        boolean premium
    }

    UserService ..> SubscriptionService : crée l'abonnement
    UserService ..> RegisterDTO
    UserService ..> PublicUser
    RecipeService ..> RecipeForm
    RecipeService ..> RecipeDTO
    RecipeService ..> PriceService
    SearchService ..> FeasibilityResult
    WorkshopService ..> CookingPlan
    ProfileService ..> PublicProfile
    ProfileService ..> SubscriptionService
```

## 3. Architecture MVC : controllers, services, repositories

```mermaid
classDiagram
    direction LR

    class HomeController {
        +GET /
    }
    class AuthController {
        +GET/POST /register
        +GET/POST /login
        +GET /logout
    }
    class RecipeController {
        +GET /recipes
        +GET /recipes/id
        +GET/POST /recipes/new
        +GET/POST /recipes/id/edit
        +POST /recipes/id/delete
    }
    class ReviewController {
        +POST /recipes/id/reviews
        +POST /recipes/id/reviews/reviewId/delete
    }
    class FridgeController {
        +GET/POST /fridge
    }
    class AccountController {
        +GET /account
        +POST /account/allergies
        +POST /account/utensils
        +GET /account/pantry
        +POST /account/pantry
        +POST /account/pantry/id/delete
        +GET /account/recipes
        +POST /recipes/id/favorite
        +POST /account/favorites/id/remove
        +GET /offers
        +POST /offers/premium
    }
    class UserController {
        +GET /users/id
    }
    class WorkshopController {
        +GET /workshops
        +GET/POST /workshops/new
        +GET /workshops/id
        +GET/POST /workshops/join/code
        +POST /workshops/id/leave
        +POST /workshops/id/delete
    }
    class AdminController {
        +GET/POST /admin/ingredients
        +GET/POST /admin/utensils
        +GET/POST /admin/allergens
    }
    class RecipeApiController {
        <<RestController>>
        +GET /api/v1/recipes
        +GET /api/v1/recipes/id
        +POST /api/v1/recipes
        +PUT /api/v1/recipes/id
        +DELETE /api/v1/recipes/id
    }
    class LoginInterceptor {
        +preHandle() boolean
    }
    class PremiumRecipeInterceptor {
        +preHandle() boolean
    }

    class UserService
    class SubscriptionService
    class RecipeService
    class ReviewService
    class PantryService
    class SearchService
    class PriceService
    class WorkshopService
    class ProfileService
    class FileStorageService

    class UserRepository {
        <<JpaRepository>>
        +findByEmail(String) Optional~User~
        +findByUsername(String) Optional~User~
        +existsByEmail(String) boolean
        +existsByUsername(String) boolean
    }
    class RecipeRepository {
        <<JpaRepository>>
        +findAllByOrderByCreatedAtDesc() List~Recipe~
        +findByAuthorIdOrderByCreatedAtDesc(Long) List~Recipe~
        +search(q, category, vegetarian, maxTime, sort) List~Recipe~
        +findCandidates(Integer maxTime, boolean vegetarian, boolean vegan) List~Recipe~
    }
    class ReviewRepository {
        <<JpaRepository>>
        +findByUserIdAndRecipeId(Long, Long) Optional~Review~
        +averageForRecipe(Long recipeId) Double
        +countByRating(Long recipeId) List
        +topRecipeIdsSince(LocalDateTime, Pageable) List~Long~
    }
    class PantryItemRepository {
        <<JpaRepository>>
        +findByUser(User) List~PantryItem~
    }
    class WorkshopRepository {
        <<JpaRepository>>
        +findByMember(Long userId) List~Workshop~
        +findByInviteCode(String) Optional~Workshop~
        +deleteByRecipeId(Long)
    }
    class SubscriptionRepository {
        <<JpaRepository>>
        +findByUser(User) Optional~Subscription~
    }
    class IngredientRepository {
        <<JpaRepository>>
    }
    class UtensilRepository {
        <<JpaRepository>>
    }
    class AllergenRepository {
        <<JpaRepository>>
    }

    HomeController --> RecipeService
    HomeController --> ReviewService
    AuthController --> UserService
    RecipeController --> RecipeService
    RecipeController --> ReviewService
    RecipeController --> UserService
    RecipeController --> FileStorageService
    ReviewController --> ReviewService
    FridgeController --> SubscriptionService
    FridgeController --> PantryService
    FridgeController --> SearchService
    AccountController --> UserService
    AccountController --> SubscriptionService
    AccountController --> PantryService
    UserController --> ProfileService
    WorkshopController --> WorkshopService
    WorkshopController --> RecipeService
    AdminController --> IngredientRepository
    AdminController --> UtensilRepository
    AdminController --> AllergenRepository
    RecipeApiController --> RecipeService
    PremiumRecipeInterceptor --> SubscriptionService

    UserService --> UserRepository
    UserService --> AllergenRepository
    UserService --> UtensilRepository
    UserService --> RecipeRepository
    SubscriptionService --> SubscriptionRepository
    RecipeService --> RecipeRepository
    RecipeService --> IngredientRepository
    RecipeService --> UtensilRepository
    RecipeService --> WorkshopRepository
    RecipeService --> PriceService
    ReviewService --> ReviewRepository
    ReviewService --> RecipeRepository
    ReviewService --> UserRepository
    PantryService --> PantryItemRepository
    PantryService --> IngredientRepository
    SearchService --> RecipeRepository
    SearchService --> PantryItemRepository
    SearchService --> PriceService
    PriceService --> PantryItemRepository
    WorkshopService --> WorkshopRepository
    WorkshopService --> RecipeRepository
    WorkshopService --> UserRepository
    ProfileService --> UserRepository
    ProfileService --> RecipeRepository
    ProfileService --> ReviewRepository
```

Chaque controller renvoie une vue Thymeleaf (sauf `RecipeApiController`, qui renvoie du JSON). `LoginInterceptor` protège `/fridge`, `/account/**`, `/offers/**`, `/recipes/new`, `/recipes/*/edit`, `/recipes/*/delete`, `/recipes/*/reviews`, `/recipes/*/favorite`, `/workshops` et `/workshops/**`, `/admin/**` (rôle `ADMIN`). `PremiumRecipeInterceptor` protège la fiche `/recipes/{id}` d'une recette premium : un visiteur est envoyé vers `/login`, un compte FREE vers `/offers` (`SubscriptionService.canView`).

## 4. Séquence « Inscription »

```mermaid
sequenceDiagram
    actor V as Visiteur
    participant C as AuthController
    participant US as UserService
    participant UR as UserRepository
    participant PE as PasswordEncoder
    participant SS as SubscriptionService

    V->>C: POST /register (username, email, password, confirmPassword)
    C->>C: @Valid RegisterDTO (email, 8 caractères min)
    alt erreurs de validation
        C-->>V: auth/register.html + messages d'erreur
    else formulaire valide
        C->>US: register(dto)
        US->>US: password == confirmPassword ?
        US->>UR: existsByEmail(email), existsByUsername(username)
        UR-->>US: false
        US->>PE: encode(password)
        PE-->>US: hash BCrypt
        US->>UR: save(user)
        US->>SS: createFree(user)
        US-->>C: User
        C-->>V: redirect:/login + message flash « Compte créé »
    end
```

## 5. Séquence « Connexion et page protégée »

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant C as AuthController
    participant US as UserService
    participant UR as UserRepository
    participant PE as PasswordEncoder
    participant S as HttpSession
    participant I as LoginInterceptor

    U->>C: POST /login (email, password)
    C->>US: authenticate(email, password)
    US->>UR: findByEmail(email)
    UR-->>US: Optional de User
    US->>PE: matches(password, hash)
    alt identifiants invalides
        PE-->>US: false
        US-->>C: BusinessException
        C-->>U: auth/login.html + « Email ou mot de passe incorrect »
    else identifiants valides
        PE-->>US: true
        US-->>C: User
        C->>US: toPublicUser(user)
        C->>S: setAttribute("user", publicUser)
        C-->>U: redirect vers la page demandée, sinon /
    end
    U->>I: GET /fridge
    I->>S: getAttribute("user")
    alt pas de session
        I-->>U: redirect:/login
    else connecté
        I-->>U: la requête continue vers FridgeController
    end
```

## 6. Séquence « Créer une recette » (associations 1-N et N-N)

```mermaid
sequenceDiagram
    actor U as Utilisateur connecté
    participant C as RecipeController
    participant FS as FileStorageService
    participant RS as RecipeService
    participant IR as IngredientRepository
    participant UtR as UtensilRepository
    participant RR as RecipeRepository

    U->>C: GET /recipes/new
    C-->>U: recipes/form.html (ingrédients, ustensiles, catégories)
    Note right of U: remplit lignes, étapes<br/>et ustensiles
    U->>C: POST /recipes/new (RecipeForm + image)
    C->>FS: store(imageFile)
    FS-->>C: imageUrl (fichier dans uploads/)
    C->>RS: saveForm(form, author, imageUrl)
    loop pour chaque IngredientLineForm
        RS->>IR: findById(ingredientId)
        RS->>RS: new RecipeIngredient(quantity, unit) liée à la recette (1-N)
    end
    loop pour chaque StepForm
        RS->>RS: new Step(order, title, instruction, tip) liée à la recette (1-N)
    end
    RS->>UtR: findAllById(utensilIds)
    RS->>RS: recipe.setUtensils(...) (N-N)
    RS->>RR: save(recipe) (cascade vers steps et ingredients)
    RR-->>RS: Recipe
    RS-->>C: Recipe
    C-->>U: redirect:/recipes/{id} + « Recette créée ! »
```

## 7. Séquence « Frigo Magique »

```mermaid
sequenceDiagram
    actor U as Utilisateur connecté
    participant C as FridgeController
    participant SS as SubscriptionService
    participant PS as PantryService
    participant SE as SearchService
    participant RR as RecipeRepository

    U->>C: POST /fridge (ingrédients et ustensiles cochés, portions, temps, régime, allergènes)
    C->>SS: checkFridgeSearch(user)
    alt compte FREE et 3 recherches déjà faites aujourd'hui
        SS-->>C: false
        C-->>U: redirect:/offers + « limite de 3 recherches par jour »
    else autorisé
        SS-->>C: true (la recherche est comptée)
        C->>PS: setFromFridge(user, ingredientIds, utensilIds)
        C-->>U: redirect:/fridge (avec les critères)
        U->>C: GET /fridge
        C->>PS: checkedIngredientIds(user)
        C->>SE: search(user, servings, maxTime, diet, category, excludedAllergenIds)
        SE->>RR: findCandidates(maxTime, vegetarian, vegan)
        RR-->>SE: List de Recipe
        loop pour chaque recette
            SE->>SE: écarte la recette si elle contient un allergène exclu
            SE->>SE: evaluate : ingrédients couverts, score, ustensiles manquants, coût du complément
        end
        SE->>SE: garde score >= 0,7 puis trie (score, puis coût)
        SE-->>C: List de FeasibilityResult
        C-->>U: fridge.html : « 100 % de vos ingrédients », « Manque 1 ingrédient (+0,80 €) »
    end
```

## 8. Séquence « Noter et commenter une recette »

```mermaid
sequenceDiagram
    actor U as Utilisateur connecté
    participant C as ReviewController
    participant RV as ReviewService
    participant RR as RecipeRepository
    participant RVR as ReviewRepository

    U->>C: POST /recipes/{id}/reviews (rating=5, comment)
    C->>RV: rate(userId, id, 5, comment)
    RV->>RR: findById(id)
    RR-->>RV: Recipe
    alt l'utilisateur est l'auteur de la recette
        RV-->>C: BusinessException « Vous ne pouvez pas noter votre propre recette. »
    else rating hors de 1 à 5
        RV-->>C: BusinessException
    else cas normal
        RV->>RVR: findByUserIdAndRecipeId(userId, id)
        alt avis déjà existant
            RVR-->>RV: Review
            RV->>RV: remplace rating et comment
        else premier avis
            RVR-->>RV: vide
            RV->>RV: new Review(...)
        end
        RV->>RVR: save(review)
        RV->>RV: refreshAverage(recipe)
        RV-->>C: Review
    end
    C-->>U: redirect:/recipes/{id}#reviews + message flash
```

## 9. Séquence « Rejoindre un atelier par son lien d'invitation »

```mermaid
sequenceDiagram
    actor U as Utilisateur connecté
    participant C as WorkshopController
    participant WS as WorkshopService
    participant WR as WorkshopRepository

    U->>C: POST /workshops/join/{code}
    C->>WS: join(code, userId)
    WS->>WR: findByInviteCode(code)
    alt code inconnu
        WR-->>WS: vide
        WS-->>C: 404
        C-->>U: page 404
    else code valide
        WR-->>WS: Workshop
        alt déjà membre, son propre atelier ou équipe complète
            WS-->>C: BusinessException
            C-->>U: redirect:/workshops/join/{code} + message d'erreur
        else
            WS->>WS: workshop.getParticipants().add(user) (N-N)
            WS-->>C: Workshop
            C-->>U: redirect:/workshops/{id} + « Vous avez rejoint l'équipe »
        end
    end
```

## 10. Séquence « API REST : créer et supprimer une recette depuis Bruno »

```mermaid
sequenceDiagram
    actor B as Bruno (client HTTP)
    participant A as RecipeApiController
    participant RS as RecipeService
    participant UR as UserRepository
    participant WR as WorkshopRepository
    participant RR as RecipeRepository

    B->>A: POST /api/v1/recipes (JSON RecipeDTO)
    A->>A: @Valid RecipeDTO
    alt JSON invalide
        A-->>B: 400 Bad Request + messages de validation
    else valide
        A->>RS: createFromDto(dto)
        RS->>UR: findById(authorId)
        RS->>RR: save(recipe)
        RR-->>RS: Recipe
        RS-->>A: Recipe
        A-->>B: 201 Created + RecipeDTO
    end
    B->>A: DELETE /api/v1/recipes/42
    A->>RS: deleteById(42)
    alt recette introuvable
        RS-->>A: 404
        A-->>B: 404 Not Found
    else supprimée
        RS->>RS: retire la recette des favoris (N-N)
        RS->>WR: deleteByRecipeId(42)
        RS->>RR: delete(recipe)
        A-->>B: 204 No Content
    end
```
