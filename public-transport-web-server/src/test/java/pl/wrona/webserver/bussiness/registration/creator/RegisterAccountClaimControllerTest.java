package pl.wrona.webserver.bussiness.registration.creator;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import pl.wrona.webserver.bussiness.registration.HttpServletRequestUtils;
import pl.wrona.webserver.bussiness.registration.RegisterAccountClaimController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegisterAccountClaimControllerTest {

    @Test
    void readsTheFirstForwardedAddress() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn(" 203.0.113.10, 10.0.0.1 ");

        assertThat(HttpServletRequestUtils.clientIp(request)).isEqualTo("203.0.113.10");
    }

    @Test
    void fallsBackToTheRemoteAddress() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("192.0.2.8");

        assertThat(HttpServletRequestUtils.clientIp(request)).isEqualTo("192.0.2.8");
    }
}
