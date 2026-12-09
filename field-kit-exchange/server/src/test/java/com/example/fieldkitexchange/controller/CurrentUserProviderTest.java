package com.example.fieldkitexchange.controller;

import java.util.Optional;
import java.util.UUID;

import com.example.fieldkitexchange.domain.User;
import com.example.fieldkitexchange.domain.UserRole;
import com.example.fieldkitexchange.repository.UserRepository;
import com.example.fieldkitexchange.service.CurrentUserProvider;
import com.example.fieldkitexchange.service.impl.DevCurrentUserProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CurrentUserProviderTest.CurrentUserTestController.class)
@Import({GlobalExceptionHandler.class, DevCurrentUserProvider.class,
        CurrentUserProviderTest.CurrentUserTestController.class,
        CurrentUserProviderTest.OwnershipTestService.class})
@ActiveProfiles("dev")
class CurrentUserProviderTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void existingUsers_areResolvedSeparatelyForEachRequest() throws Exception {
        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        when(userRepository.findById(aliceId))
                .thenReturn(Optional.of(new User("alice@example.com", "Alice", UserRole.USER)));
        when(userRepository.findById(bobId))
                .thenReturn(Optional.of(new User("bob@example.com", "Bob", UserRole.USER)));

        mockMvc.perform(get("/test/current-user").header("X-Dev-User-Id", aliceId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("Alice"));
        mockMvc.perform(get("/test/current-user").header("X-Dev-User-Id", bobId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("Bob"));
        expectUnauthorized(get("/test/current-user"));
    }

    @Test
    void missingHeader_returns401() throws Exception {
        expectUnauthorized(get("/test/current-user"));
        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "not-a-uuid", "1-1-1-1-1"})
    void blankOrMalformedHeader_returns401WithoutDatabaseLookup(String header) throws Exception {
        expectUnauthorized(get("/test/current-user").header("X-Dev-User-Id", header));
        verifyNoInteractions(userRepository);
    }

    @Test
    void unknownUser_returns401() throws Exception {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        expectUnauthorized(get("/test/current-user").header("X-Dev-User-Id", userId.toString()));
    }

    private void expectUnauthorized(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.details").isEmpty());
    }

    // Test-only endpoint and service exercise the ownership flow without adding a public API.
    @RestController
    static class CurrentUserTestController {
        private final OwnershipTestService service;

        CurrentUserTestController(OwnershipTestService service) {
            this.service = service;
        }

        @GetMapping("/test/current-user")
        String currentUser() {
            return service.ownerName();
        }
    }

    static class OwnershipTestService {
        private final CurrentUserProvider currentUserProvider;

        OwnershipTestService(CurrentUserProvider currentUserProvider) {
            this.currentUserProvider = currentUserProvider;
        }

        String ownerName() {
            return currentUserProvider.getCurrentUser().getDisplayName();
        }
    }
}
