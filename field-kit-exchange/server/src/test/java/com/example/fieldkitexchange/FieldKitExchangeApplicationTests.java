package com.example.fieldkitexchange;

import com.example.fieldkitexchange.config.DevelopmentDataSeeder;
import com.example.fieldkitexchange.service.CurrentUserProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class FieldKitExchangeApplicationTests {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextLoads() {
    }

    @Test
    void withoutDevProfile_developmentSeederIsNotRegistered() {
        assertThat(context.getBeansOfType(DevelopmentDataSeeder.class)).isEmpty();
    }

    @Test
    void withoutDevProfile_developmentCurrentUserProviderIsNotRegistered() {
        assertThat(context.getBeansOfType(CurrentUserProvider.class)).isEmpty();
    }
}
