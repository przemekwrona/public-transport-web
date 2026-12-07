package pl.wrona.webserver.bussiness.registration.creator;

import jakarta.mail.MessagingException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.wrona.webserver.mail.MailDeliveryException;

@Component
@AllArgsConstructor
public class RegisterAccountConfirmationMailListener {

    private final RegisterAccountConfirmationMailService confirmationMailService;

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onConfirmationRequested(RegisterAccountConfirmationRequestedEvent event) {
        try {
            confirmationMailService.send(event.email(), event.entityName(), event.token(), event.tokenExpiresAt());
        } catch (MessagingException exception) {
            throw new MailDeliveryException(event.email(), exception);
        }
    }
}
