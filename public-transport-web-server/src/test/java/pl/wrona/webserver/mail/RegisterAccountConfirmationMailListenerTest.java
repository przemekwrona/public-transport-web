package pl.wrona.webserver.mail;

import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import pl.wrona.webserver.bussiness.registration.creator.RegisterAccountConfirmationRequestedEvent;
import pl.wrona.webserver.bussiness.registration.creator.RegisterAccountConfirmationMailListener;
import pl.wrona.webserver.bussiness.registration.creator.RegisterAccountConfirmationMailService;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RegisterAccountConfirmationMailListenerTest {

    private final RegisterAccountConfirmationMailService mailService = mock(RegisterAccountConfirmationMailService.class);
    private final RegisterAccountConfirmationMailListener listener = new RegisterAccountConfirmationMailListener(mailService);

    @Test
    void sendsTheConfirmationFromTheEvent() throws Exception {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 11, 22, 16, 15);
        String token = "signed.token";
        listener.onConfirmationRequested(new RegisterAccountConfirmationRequestedEvent(
                "biuro@gmina.pl", "Gmina Przykład", token, expiresAt));

        verify(mailService).send("biuro@gmina.pl", "Gmina Przykład", token, expiresAt);
    }

    @Test
    void wrapsADeliveryFailure() throws Exception {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 11, 22, 16, 15);
        String token = "signed.token";
        doThrow(new MessagingException("down")).when(mailService).send("biuro@gmina.pl", "Gmina Przykład", token, expiresAt);

        assertThatThrownBy(() -> listener.onConfirmationRequested(new RegisterAccountConfirmationRequestedEvent(
                "biuro@gmina.pl", "Gmina Przykład", token, expiresAt)))
                .isInstanceOf(MailDeliveryException.class);
    }
}
