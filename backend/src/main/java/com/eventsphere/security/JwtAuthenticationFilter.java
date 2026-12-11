package com.eventsphere.security;

import com.eventsphere.common.ApiResponse;
import com.eventsphere.user.User;
import com.eventsphere.user.UserRepository;
import com.eventsphere.user.UserStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final SessionSecurityService sessionSecurityService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            SessionSecurityService sessionSecurityService,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.jwtService = jwtService;
        this.sessionSecurityService = sessionSecurityService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtService.parseAndValidate(token);
            Long userId = claims.get("uid", Long.class);
            UUID sessionId = UUID.fromString(claims.get("sid", String.class));

            SessionSecurityService.ValidationResult result = sessionSecurityService.validateAndTrackRequest(sessionId);
            if (result != SessionSecurityService.ValidationResult.VALID) {
                writeUnauthorized(response, result.name(), "Session is invalid or expired: " + result.name());
                return;
            }

            User user = userRepository.findById(userId).orElse(null);
            if (user == null || user.getStatus() == UserStatus.SUSPENDED) {
                writeUnauthorized(response, "ACCOUNT_UNAVAILABLE", "User account is suspended or unavailable");
                return;
            }

            List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                    .map(r -> new SimpleGrantedAuthority("ROLE_" + r.getName().name()))
                    .toList();

            AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail(), sessionId, authorities);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException ex) {
            writeUnauthorized(response, "INVALID_TOKEN", "Invalid or expired access token");
        }
    }

    private void writeUnauthorized(HttpServletResponse response, String code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(code, message));
    }
}
