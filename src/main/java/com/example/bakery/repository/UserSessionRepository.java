package com.example.bakery.repository;

import com.example.bakery.model.UserSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    // Для обычного поиска
    Optional<UserSession> findByRefreshToken(String refreshToken);

    // Для обновления пары: блокируем строку, чтобы два параллельных запроса не обменяли один refresh
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM UserSession s WHERE s.refreshToken = :refreshToken")
    Optional<UserSession> findByRefreshTokenWithLock(String refreshToken);
}