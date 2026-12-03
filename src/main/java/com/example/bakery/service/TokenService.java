package com.example.bakery.service;

import com.example.bakery.exception.UnauthorizedException;
import com.example.bakery.model.SessionStatus;
import com.example.bakery.model.User;
import com.example.bakery.model.UserSession;
import com.example.bakery.repository.UserRepository;
import com.example.bakery.repository.UserSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class TokenService {

    private final JwtService jwtService;
    private final UserSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final SessionStatusService sessionStatusService;

    public TokenService(JwtService jwtService,
                        UserSessionRepository sessionRepository,
                        UserRepository userRepository,
                        SessionStatusService sessionStatusService) {
        this.jwtService = jwtService;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.sessionStatusService = sessionStatusService;
    }

    public record TokenPair(String accessToken, String refreshToken) {}

    @Transactional
    public TokenPair issueTokens(User user, String deviceId) {
        if (user == null || !user.isEnabled() || !user.isAccountNonLocked()) {
            throw new UnauthorizedException("Недопустимое состояние пользователя");
        }

        String accessToken = jwtService.generateAccessToken(user.getUsername());
        String refreshToken = jwtService.generateRefreshToken(user.getUsername());

        Instant accessExpiry = jwtService.getExpiration(accessToken);
        Instant refreshExpiry = jwtService.getExpiration(refreshToken);

        UserSession session = new UserSession();
        session.setUsername(user.getUsername());
        session.setDeviceId(deviceId);
        session.setAccessToken(accessToken);
        session.setRefreshToken(refreshToken);
        session.setAccessTokenExpiry(accessExpiry);
        session.setRefreshTokenExpiry(refreshExpiry);
        session.setStatus(SessionStatus.ACTIVE);

        sessionRepository.save(session);

        return new TokenPair(accessToken, refreshToken);
    }

    @Transactional
    public TokenPair refreshTokens(String refreshToken) {
        if (!jwtService.isValidRefreshToken(refreshToken)) {
            throw new UnauthorizedException("Неверный или просроченный refresh-токен");
        }

        Optional<UserSession> sessionOpt = sessionRepository.findByRefreshTokenWithLock(refreshToken);
        if (sessionOpt.isEmpty()) {
            throw new UnauthorizedException("Сессия не найдена");
        }
        UserSession oldSession = sessionOpt.get();

        String username = jwtService.getUsername(refreshToken);

        if (!oldSession.getUsername().equals(username)) {
            throw new UnauthorizedException("Несоответствие владельца токена");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("Пользователь не найден"));

        if (!user.isEnabled() || !user.isAccountNonLocked()) {
            throw new UnauthorizedException("Недопустимое состояние пользователя");
        }

        if (oldSession.getStatus() == SessionStatus.USED) {
            sessionStatusService.markAsRevoked(oldSession);
            throw new UnauthorizedException("Refresh-токен уже был использован (сессия отозвана)");
        }

        if (oldSession.getStatus() == SessionStatus.REVOKED) {
            throw new UnauthorizedException("Сессия уже отозвана");
        }

        if (oldSession.getStatus() != SessionStatus.ACTIVE) {
            throw new UnauthorizedException("Недопустимый статус сессии");
        }

        if (oldSession.getRefreshTokenExpiry().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh-токен истёк");
        }

        oldSession.setStatus(SessionStatus.USED);
        sessionRepository.save(oldSession);

        String newAccessToken = jwtService.generateAccessToken(username);
        String newRefreshToken = jwtService.generateRefreshToken(username);

        Instant newAccessExpiry = jwtService.getExpiration(newAccessToken);
        Instant newRefreshExpiry = jwtService.getExpiration(newRefreshToken);

        UserSession newSession = new UserSession();
        newSession.setUsername(username);
        newSession.setDeviceId(oldSession.getDeviceId());
        newSession.setAccessToken(newAccessToken);
        newSession.setRefreshToken(newRefreshToken);
        newSession.setAccessTokenExpiry(newAccessExpiry);
        newSession.setRefreshTokenExpiry(newRefreshExpiry);
        newSession.setStatus(SessionStatus.ACTIVE);

        sessionRepository.save(newSession);

        return new TokenPair(newAccessToken, newRefreshToken);
    }
}