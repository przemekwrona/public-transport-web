package pl.wrona.webserver.bussiness.registration.creator;

import java.time.LocalDateTime;

public record RegisterAccountConfirmationRequestedEvent(
        String email,
        String entityName,
        String token,
        LocalDateTime tokenExpiresAt
) {
}
