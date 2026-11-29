package com.cookiecode.cookieapp.repository;

import com.cookiecode.cookieapp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Provisoire : à fusionner avec celui d'Amina / Danika. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);
}
