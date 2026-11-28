package com.cookiecode.cookieapp.service;

import com.cookiecode.cookieapp.model.Recipe;
import com.cookiecode.cookieapp.model.User;
import com.cookiecode.cookieapp.repository.IngredientRepository;
import com.cookiecode.cookieapp.repository.RecipeRepository;
import com.cookiecode.cookieapp.repository.UserRepository;
import com.cookiecode.cookieapp.repository.UtensilRepository;
import com.cookiecode.cookieapp.repository.WorkshopRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Deleting a recipe also deletes its workshops and removes it from favorites
@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {

    @Mock private RecipeRepository recipeRepository;
    @Mock private UserRepository userRepository;
    @Mock private IngredientRepository ingredientRepository;
    @Mock private UtensilRepository utensilRepository;
    @Mock private PriceService priceService;
    @Mock private WorkshopRepository workshopRepository;

    @InjectMocks private RecipeService service;

    @Test
    void deletingARecipeDeletesItsWorkshopsFirst() {
        Recipe recipe = new Recipe();
        recipe.setId(4L);
        User fan = new User();
        fan.getFavorites().add(recipe);
        recipe.getUsers().add(fan);
        when(recipeRepository.findById(4L)).thenReturn(Optional.of(recipe));

        service.deleteById(4L);

        // workshops must go before the recipe, otherwise the FK workshop.recipe_id blocks the delete
        InOrder order = inOrder(workshopRepository, recipeRepository);
        order.verify(workshopRepository).deleteByRecipeId(4L);
        order.verify(recipeRepository).delete(recipe);
        assertFalse(fan.getFavorites().contains(recipe));
    }
}
