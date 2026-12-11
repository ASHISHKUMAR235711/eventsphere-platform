package com.eventsphere.security;

import com.eventsphere.auth.RefreshTokenRepository;
import com.eventsphere.auth.UserSession;
import com.eventsphere.auth.UserSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class SessionSecurityService {
    private final StringRedisTemplate redisTemplate;
    private final UserSessionRepository sessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final long inactivityMinutes;
    private final long absoluteHours;
    private final long maxRequests;

    public SessionSecurityService(
            StringRedisTemplate redisTemplate,
            UserSessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository,
            @Value("${eventsphere.security.session.inactivity-minutes:15}") long inactivityMinutes,
            @Value("${eventsphere.security.session.absolute-hours:8}") long absoluteHours,
            @Value("${eventsphere.security.session.max-requests:500}") long maxRequests
    ) {
        this.redisTemplate = redisTemplate;
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.inactivityMinutes = inactivityMinutes;
        this.absoluteHours = absoluteHours;
        this.maxRequests = maxRequests;
    }

    public enum ValidationResult {
        VALID,
        NOT_FOUND_OR_REVOKED,
        ABSOLUTE_EXPIRED,
        INACTIVITY_EXPIRED,
        REQUEST_LIMIT_EXCEEDED
    }

    @Transactional
    public ValidationResult validateAndTrackRequest(UUID sessionId) {
        UserSession session = sessionRepository.findById(sessionId).orElse(null);
        if (session == null || !session.isActive()) {
            return ValidationResult.NOT_FOUND_OR_REVOKED;
        }

        Instant now = Instant.now();
        if (now.isAfter(session.getExpiresAt()) || now.isAfter(session.getCreatedAt().plus(Duration.ofHours(absoluteHours)))) {
            revokeSession(session, "ABSOLUTE_EXPIRATION");
            return ValidationResult.ABSOLUTE_EXPIRED;
        }

        if (now.isAfter(session.getLastActivityAt().plus(Duration.ofMinutes(inactivityMinutes)))) {
            revokeSession(session, "INACTIVITY_TIMEOUT");
            return ValidationResult.INACTIVITY_EXPIRED;
        }

        // Atomic Redis increment to prevent concurrent requests bypassing the 500-request limit
        String key = "session:req:" + sessionId;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofHours(absoluteHours + 1));
        }
        if (count != null && count > maxRequests) {
            revokeSession(session, "REQUEST_LIMIT_EXCEEDED");
            return ValidationResult.REQUEST_LIMIT_EXCEEDED;
        }

        session.setLastActivityAt(now);
        sessionRepository.save(session);
        return ValidationResult.VALID;
    }

    @Transactional
    public void revokeSession(UserSession session, String reason) {
        session.setActive(false);
        session.setRevokedAt(Instant.now());
        session.setRevocationReason(reason);
        sessionRepository.save(session);
        refreshTokenRepository.revokeAllBySessionId(session.getId());
    }
}
