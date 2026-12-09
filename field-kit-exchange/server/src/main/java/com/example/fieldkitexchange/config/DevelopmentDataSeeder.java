package com.example.fieldkitexchange.config;

import com.example.fieldkitexchange.domain.User;
import com.example.fieldkitexchange.domain.UserRole;
import com.example.fieldkitexchange.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
public class DevelopmentDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;

    public DevelopmentDataSeeder(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUser("alice@example.com", "Alice", UserRole.USER);
        seedUser("bob@example.com", "Bob", UserRole.USER);
        seedUser("admin@example.com", "Admin", UserRole.ADMIN);
    }

    private void seedUser(String email, String displayName, UserRole role) {
        // Preserve existing accounts and their data on subsequent starts.
        if (!userRepository.existsByEmailIgnoreCase(email)) {
            userRepository.save(new User(email, displayName, role));
        }
    }
}
