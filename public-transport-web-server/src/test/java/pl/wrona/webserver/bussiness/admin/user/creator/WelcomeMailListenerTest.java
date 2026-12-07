package pl.wrona.webserver.bussiness.admin.user.creator;

import org.junit.jupiter.api.Test;
import pl.wrona.webserver.bussiness.registration.creator.RegisterAccountClaimMailService;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class WelcomeMailListenerTest {

    WelcomeMailService welcomeMailService = mock(WelcomeMailService.class);

    @Test
    void sendsTheWelcomeMailAfterTheAccountIsStored() throws Exception {
        RegisterAccountClaimMailService registerAccountClaimMailService = mock(RegisterAccountClaimMailService.class);
        WelcomeMailListener listener = new WelcomeMailListener(welcomeMailService);

        listener.sendWelcomeMail(new UserCreatedEvent("jan", "jan@example.com"));

        verify(registerAccountClaimMailService).send("jan@example.com", "jan");
    }
}
