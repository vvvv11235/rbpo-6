package com.example.bakery.service;

import com.example.bakery.model.SessionStatus;
import com.example.bakery.model.UserSession;
import com.example.bakery.repository.UserSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionStatusService {

    private final UserSessionRepository sessionRepository;

    public SessionStatusService(UserSessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAsRevoked(UserSession session) {
        session.setStatus(SessionStatus.REVOKED);
        sessionRepository.save(session);
    }
}