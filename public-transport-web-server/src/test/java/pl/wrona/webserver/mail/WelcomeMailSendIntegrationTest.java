package pl.wrona.webserver.mail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.util.PropertyPlaceholderHelper;
import pl.wrona.webserver.bussiness.registration.creator.RegisterAccountClaimMailService;
import pl.wrona.webserver.config.AppProperties;
import pl.wrona.webserver.config.ThymeleafConfiguration;

import java.io.IOException;
import java.util.Properties;

@SpringJUnitConfig({
        MailConfiguration.class,
        MailService.class,
        ThymeleafConfiguration.class,
        RegisterAccountClaimMailService.class,
        WelcomeMailSendIntegrationTest.AppPropertiesConfiguration.class
})
@EnabledIfEnvironmentVariable(named = "MAIL_SEND_TEST", matches = "true")
class WelcomeMailSendIntegrationTest {

    private static final PropertyPlaceholderHelper PLACEHOLDERS = new PropertyPlaceholderHelper("${", "}", ":", true);

    @DynamicPropertySource
    static void applicationProperties(DynamicPropertyRegistry registry) throws IOException {
        Properties file = new Properties();
        try (var input = WelcomeMailSendIntegrationTest.class.getClassLoader().getResourceAsStream("application.properties")) {
            file.load(input);
        }
        file.stringPropertyNames().stream()
                .filter(name -> name.startsWith("mail.") || name.startsWith("app."))
                .forEach(name -> registry.add(name, () -> PLACEHOLDERS.replacePlaceholders(file.getProperty(name), WelcomeMailSendIntegrationTest::resolve)));
    }

    @Autowired
    private RegisterAccountClaimMailService registerAccountClaimMailService;

    @Test
    void sendsTheWelcomeMessage() throws Exception {
        registerAccountClaimMailService.send("przemekwrona25@gmail.com", "przemek");
    }

    private static String resolve(String name) {
        String value = System.getProperty(name);
        if (value == null || value.isBlank()) {
            value = System.getenv(name);
        }
        return value == null || value.isBlank() ? null : value;
    }

    @Configuration
    @EnableConfigurationProperties(AppProperties.class)
    static class AppPropertiesConfiguration {
    }
}
