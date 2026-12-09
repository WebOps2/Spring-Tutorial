package com.example.fieldkitexchange.service.impl;

import java.util.UUID;

import com.example.fieldkitexchange.domain.User;
import com.example.fieldkitexchange.exception.UnauthorizedException;
import com.example.fieldkitexchange.repository.UserRepository;
import com.example.fieldkitexchange.service.CurrentUserProvider;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

// Temporary development identity mechanism; replace with authentication in US-026.
@Service
@Profile("dev")
public class DevCurrentUserProvider implements CurrentUserProvider {

    private final ObjectProvider<HttpServletRequest> requests;
    private final UserRepository userRepository;

    public DevCurrentUserProvider(ObjectProvider<HttpServletRequest> requests, UserRepository userRepository) {
        this.requests = requests;
        this.userRepository = userRepository;
    }

    @Override
    public User getCurrentUser() {
        // Resolve lazily so non-web dev contexts (such as the seeder test) can start too.
        HttpServletRequest request = requests.getIfAvailable();
        String header = request == null ? null : request.getHeader("X-Dev-User-Id");
        if (header == null || header.isBlank()) {
            throw new UnauthorizedException("X-Dev-User-Id header is required");
        }

        UUID userId;
        try {
            userId = UUID.fromString(header);
            // UUID.fromString also accepts abbreviated groups; require the full UUID form.
            if (!userId.toString().equalsIgnoreCase(header)) {
                throw new IllegalArgumentException("Non-canonical UUID");
            }
        } catch (IllegalArgumentException exception) {
            throw new UnauthorizedException("X-Dev-User-Id must be a valid UUID");
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Current user could not be identified"));
    }
}
