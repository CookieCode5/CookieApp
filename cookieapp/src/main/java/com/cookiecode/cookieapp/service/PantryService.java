package com.cookiecode.cookieapp.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}