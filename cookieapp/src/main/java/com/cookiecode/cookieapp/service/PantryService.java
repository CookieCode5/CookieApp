package com.cookiecode.cookieapp.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.cookiecode.cookieapp.exception.BusinessException;
import com.cookiecode.cookieapp.model.Ingredient;
import com.cookiecode.cookieapp.model.PantryItem;
import com.cookiecode.cookieapp.model.User;
import com.cookiecode.cookieapp.repository.IngredientRepository;
import com.cookiecode.cookieapp.repository.PantryItemRepository;
import com.cookiecode.cookieapp.repository.UserRepository;
import com.cookiecode.cookieapp.repository.UtensilRepository;


@Service
public class PantryService {

    private final PantryItemRepository pantryRepo;
    private final IngredientRepository ingredientRepo;
    private final UtensilRepository utensilRepo;
    private final UserRepository userRepo;

    public PantryService(PantryItemRepository pantryRepo, IngredientRepository ingredientRepo,
                         UtensilRepository utensilRepo, UserRepository userRepo) {
        this.pantryRepo = pantryRepo;
        this.ingredientRepo = ingredientRepo;
        this.utensilRepo = utensilRepo;
        this.userRepo = userRepo;
    }

    @Transactional
    public void setFromFridge(User user, Set<Long> ingredientIds, Set<Long> utensilIds) {
        // Ingredients: keep checked ones, remove unchecked, add new ones
        List<PantryItem> existing = pantryRepo.findByUser(user);
        Set<Long> alreadyThere = new HashSet<>();

        for (PantryItem item : existing) {
            Long id = item.getIngredient().getId();
            if (ingredientIds.contains(id)) {
                alreadyThere.add(id);
            } else {
                pantryRepo.delete(item);
            }
        }
        for (Ingredient ing : ingredientRepo.findAllById(ingredientIds)) {
            if (!alreadyThere.contains(ing.getId())) {
                PantryItem p = new PantryItem();
                p.setUser(user);
                p.setIngredient(ing);
                p.setQuantity(null);    // "I have it"
                pantryRepo.save(p);
            }
        }

        // Utensils
        user.getUtensils().clear();
        user.getUtensils().addAll(utensilRepo.findAllById(utensilIds));
        userRepo.save(user);
    }

    @Transactional(readOnly = true)
    public Set<Long> checkedIngredientIds(User user) {
        return pantryRepo.findByUser(user).stream()
                .map(p -> p.getIngredient().getId())
                .collect(Collectors.toSet());
    }

    // Mon garde-manger: what expires first comes first, items without a date at the end
    @Transactional(readOnly = true)
    public List<PantryItem> myPantry(User user) {
        return pantryRepo.findByUser(user).stream()
                .sorted(Comparator.comparing(PantryItem::getExpirationDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(item -> item.getIngredient().getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Ingredient> allIngredients() {
        return ingredientRepo.findAll(Sort.by("name"));
    }

    // One line per ingredient (the Frigo search relies on it): adding an ingredient already there updates its line.
    // The quantity is stored in the ingredient's reference unit, so the Frigo can compare it with the recipes.
    @Transactional
    public PantryItem addItem(User user, Long ingredientId, Double quantity, LocalDate expirationDate) {
        if (ingredientId == null) {
            throw new BusinessException("Choisissez un ingrédient.");
        }
        if (quantity != null && quantity <= 0) {
            throw new BusinessException("La quantité doit être positive.");
        }
        Ingredient ingredient = ingredientRepo.findById(ingredientId)
                .orElseThrow(() -> new BusinessException("Cet ingrédient n'existe pas."));

        PantryItem item = pantryRepo.findByUser(user).stream()
                .filter(p -> p.getIngredient().getId().equals(ingredientId))
                .findFirst()
                .orElseGet(PantryItem::new);
        item.setUser(user);
        item.setIngredient(ingredient);
        item.setQuantity(quantity);
        item.setUnit(quantity == null ? null : ingredient.getReferenceUnit());
        item.setExpirationDate(expirationDate);
        return pantryRepo.save(item);
    }

    // Only the owner can remove a line of their pantry
    @Transactional
    public void removeItem(Long itemId, User user) {
        PantryItem item = pantryRepo.findById(itemId)
                .filter(p -> p.getUser().getId() == user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pantry item not found"));
        pantryRepo.delete(item);
    }
}