package com.example.bakery.config;

import com.example.bakery.model.Role;
import com.example.bakery.model.User;
import com.example.bakery.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initUsers(UserRepository repo, PasswordEncoder encoder) {
        return args -> {
            // Админ — только программно, через регистрацию его не создать
            if (!repo.existsByUsername("admin1")) {
                User admin = new User();
                admin.setUsername("admin1");
                admin.setName("Администратор");
                admin.setPassword(encoder.encode("adminpass123")); // BCrypt-хеш
                admin.setRole(Role.ADMIN);
                repo.save(admin);
            }

            // Обычный пользователь
            if (!repo.existsByUsername("user1")) {
                User user = new User();
                user.setUsername("user1");
                user.setName("Иван");
                user.setPassword(encoder.encode("userpass123"));
                user.setRole(Role.USER);
                repo.save(user);
            }
        };
    }
}