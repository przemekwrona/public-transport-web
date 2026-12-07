package pl.wrona.webserver.config;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;

@Service
@AllArgsConstructor
public class DateTimeProvider {

    private final Clock clock;

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    public Instant toInstant(LocalDateTime dateTime) {
        return dateTime.atZone(clock.getZone()).toInstant();
    }

}
