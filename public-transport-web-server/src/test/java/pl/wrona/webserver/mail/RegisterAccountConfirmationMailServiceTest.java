package pl.wrona.webserver.mail;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import pl.wrona.webserver.bussiness.registration.creator.RegisterAccountConfirmationMailService;
import pl.wrona.webserver.config.AppProperties;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RegisterAccountConfirmationMailServiceTest {

    private final MailService mailService = mock(MailService.class);
    private final RegisterAccountConfirmationMailService confirmationMailService = new RegisterAccountConfirmationMailService(
            templateEngine(),
            mailService,
            new AppProperties("http://localhost:4200/"),
            new MailProperties("mail.example.pl", 465, "smtps", "biuro@zimbra.pl", "secret", "powiadomienia@zimbra.pl", "Następna Stacja", "false"));

    @Test
    void asksTheOrganizationToConfirmWithoutThePassword() throws Exception {
        String token = "signed.token";
        confirmationMailService.send(
                "biuro@gmina.pl",
                "Gmina Przykład",
                token,
                LocalDateTime.of(2026, 11, 22, 15, 10));

        ArgumentCaptor<MailMessage> message = ArgumentCaptor.forClass(MailMessage.class);
        verify(mailService).send(message.capture());
        assertThat(message.getValue().to()).isEqualTo("biuro@gmina.pl");
        assertThat(message.getValue().subject()).isEqualTo("Potwierdź konto w Następna Stacja");
        assertThat(message.getValue().html()).isTrue();
        assertThat(message.getValue().body()).contains("Gmina Przykład");
        assertThat(message.getValue().body()).contains("10 minut");
        assertThat(message.getValue().body()).contains("22 listopada 2026, 15:10");
        assertThat(message.getValue().body()).contains("http://localhost:4200/#/register/confirm?token=" + token);
        assertThat(message.getValue().body()).contains("Hasło wyślemy po potwierdzeniu konta");
        assertThat(message.getValue().body()).doesNotContain("welcome123");
        assertThat(message.getValue().images()).contains(new MailMessage.InlineImage("logo", "mail/nastepna-stacja.png"));
    }

    private static SpringTemplateEngine templateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}
