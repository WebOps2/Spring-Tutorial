package com.example.fieldkitexchange.config;

import java.util.List;

import com.example.fieldkitexchange.domain.User;
import com.example.fieldkitexchange.domain.UserRole;
import com.example.fieldkitexchange.domain.UserStatus;
import com.example.fieldkitexchange.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("dev")
class DevelopmentDataSeederTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DevelopmentDataSeeder seeder;

    @Test
    void devStartup_seedsUsersAndRepeatedRunsPreserveTheirIds() {
        List<User> before = seededUsers();
        assertThat(before).extracting(User::getEmail, User::getDisplayName, User::getRole)
                .containsExactlyInAnyOrder(
                        tuple("alice@example.com", "Alice", UserRole.USER),
                        tuple("bob@example.com", "Bob", UserRole.USER),
                        tuple("admin@example.com", "Admin", UserRole.ADMIN));
        assertThat(before).allSatisfy(user -> {
            assertThat(user.getId()).isNotNull();
            assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
            assertThat(user.isReminderEmailsEnabled()).isTrue();
            assertThat(user.getCreatedAt()).isNotNull();
        });

        seeder.run();
        seeder.run();

        assertThat(seededUsers()).extracting(User::getId)
                .containsExactlyInAnyOrderElementsOf(before.stream().map(User::getId).toList());
        assertThat(userRepository.existsByEmailIgnoreCase("ALICE@EXAMPLE.COM")).isTrue();
    }

    private List<User> seededUsers() {
        return userRepository.findAll().stream()
                .filter(user -> List.of("alice@example.com", "bob@example.com", "admin@example.com")
                        .contains(user.getEmail().toLowerCase(java.util.Locale.ROOT)))
                .toList();
    }
}
