package pl.wrona.webserver.bussiness.admin.user.creator;

import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class WelcomeMailListenerTest {

    WelcomeMailService welcomeMailService = mock(WelcomeMailService.class);

    @Test
    void sendsTheWelcomeMailAfterTheAccountIsStored() throws Exception {
        WelcomeMailListener listener = new WelcomeMailListener(welcomeMailService);

        listener.sendWelcomeMail(new UserCreatedEvent("jan", "jan@example.com"));

        verify(welcomeMailService).send("jan@example.com", "jan");
    }
}
