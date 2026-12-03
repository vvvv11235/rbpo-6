package com.example.bakery.controller;

import com.example.bakery.model.User;
import com.example.bakery.repository.UserRepository;
import com.example.bakery.service.AuthService;
import com.example.bakery.service.TokenService;
import com.example.bakery.service.TokenService.TokenPair;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;

    public AuthController(AuthService authService,
                          TokenService tokenService,
                          AuthenticationManager authenticationManager,
                          UserRepository userRepository) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
    }

    //  ЛОГИН (200)
    @PostMapping("/login")
    public ResponseEntity<TokenPair> login(@RequestBody LoginRequest request) {
        // Проверка логина и пароля через Spring Security
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));

        // Выдаем пару токенов
        TokenPair pair = tokenService.issueTokens(user, request.deviceId());
        return ResponseEntity.ok(pair);
    }

    //  РЕГИСТРАЦИЯ (201)
    @PostMapping("/register")
    public ResponseEntity<TokenPair> register(@RequestBody RegisterRequest request) {
        // Регистрация с проверками (уникальность, пароль и т.д.)
        authService.register(request.username(), request.password(), request.name());

        // Получаем созданного пользователя
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new IllegalArgumentException("Ошибка регистрации"));

        // Сразу выдаем пару токенов
        TokenPair pair = tokenService.issueTokens(user, request.deviceId());
        return ResponseEntity.status(HttpStatus.CREATED).body(pair);
    }

    //  ОБНОВЛЕНИЕ ПАРЫ (200)
    @PostMapping("/refresh")
    public ResponseEntity<TokenPair> refresh(@RequestBody RefreshRequest request) {
        // Обработчик обновления принимает только refresh-токен
        // (проверка типа происходит внутри TokenService.refreshTokens)
        TokenPair pair = tokenService.refreshTokens(request.refreshToken());
        return ResponseEntity.ok(pair);
    }

    //  DTO
    public record LoginRequest(String username, String password, String deviceId) {}
    public record RegisterRequest(String username, String password, String name, String deviceId) {}
    public record RefreshRequest(String refreshToken) {}
}