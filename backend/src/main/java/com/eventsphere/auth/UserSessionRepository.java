package com.eventsphere.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {
    List<UserSession> findByUserIdAndActiveTrueOrderByLastActivityAtDesc(Long userId);
    List<UserSession> findByUserIdAndActiveTrue(Long userId);
}
