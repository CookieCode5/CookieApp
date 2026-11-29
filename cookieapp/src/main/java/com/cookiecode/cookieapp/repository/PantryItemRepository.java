package com.cookiecode.cookieapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cookiecode.cookieapp.model.PantryItem;
import com.cookiecode.cookieapp.model.User;

public interface PantryItemRepository extends JpaRepository<PantryItem, Long> {
    List<PantryItem> findByUser(User user);
}
