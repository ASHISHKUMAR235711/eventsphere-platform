package com.eventsphere.security;

import org.springframework.security.core.GrantedAuthority;
import java.util.Collection;
import java.util.UUID;

public record AuthenticatedUser(
        Long userId,
        String email,
        UUID sessionId,
        Collection<? extends GrantedAuthority> authorities
) {}
