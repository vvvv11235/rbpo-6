package com.example.bakery.service;

import com.example.bakery.exception.ConflictException;
import com.example.bakery.model.Role;
import com.example.bakery.model.User;
import com.example.bakery.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(String username, String rawPassword, String displayName) {
        // 1. Уникальность логина → 409 Conflict
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Пользователь с таким логином уже существует");
        }
        // 2. Надёжность пароля → 400 Bad Request
        validatePassword(rawPassword);
        // 3. Создание. Роль USER жёстко — эскалацию привилегий запрещаем.
        User user = new User();
        user.setUsername(username);
        user.setName(displayName != null ? displayName : username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(Role.USER);
        user.setEnabled(true);
        user.setAccountNonLocked(true);
        userRepository.save(user);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Пароль должен содержать не менее 8 символов");
        }
        if (!password.matches(".*[A-Za-z].*")) {
            throw new IllegalArgumentException("Пароль должен содержать хотя бы одну букву");
        }
        if (!password.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Пароль должен содержать хотя бы одну цифру");
        }
    }
}