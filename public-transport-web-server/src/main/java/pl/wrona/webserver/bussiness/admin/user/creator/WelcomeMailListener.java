package pl.wrona.webserver.bussiness.admin.user.creator;

import jakarta.mail.MessagingException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@AllArgsConstructor
public class WelcomeMailListener {

    private final WelcomeMailService welcomeMailService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendWelcomeMail(UserCreatedEvent event) throws MessagingException {
        welcomeMailService.send(event.email(), event.username());
    }
}
