package com.example.bakery.repository;

import com.example.bakery.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Нужен для CustomUserDetailsService: Spring Security ищет пользователя по логину
    Optional<User> findByUsername(String username);

    // Нужен для AuthService при регистрации: проверка уникальности логина
    boolean existsByUsername(String username);
}