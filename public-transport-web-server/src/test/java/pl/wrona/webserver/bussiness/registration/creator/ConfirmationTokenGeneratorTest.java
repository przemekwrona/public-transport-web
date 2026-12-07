package pl.wrona.webserver.bussiness.registration.creator;

import org.junit.jupiter.api.Test;
import pl.wrona.webserver.exception.BusinessException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfirmationTokenGeneratorTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-22T15:00:00Z"), ZoneOffset.UTC);
    private static final String SECRET = "0123456789abcdef0123456789abcdef";
    private static final String PASSWORD_SECRET = "fedcba9876543210fedcba9876543210";

    private final ConfirmationTokenGenerator generator = new ConfirmationTokenGenerator(SECRET, PASSWORD_SECRET, CLOCK);

    @Test
    void encodesTheClaimAndAnExpiryTenMinutesAhead() {
        Instant expiresAt = CLOCK.instant().plus(ConfirmationTokenGenerator.TTL);

        String token = generator.encode(7L, expiresAt);
        ConfirmationTokenGenerator.ConfirmationToken decoded = generator.decode(token);

        assertThat(decoded.claimId()).isEqualTo(7L);
        assertThat(decoded.expiresAt()).isEqualTo(expiresAt);
        assertThat(decoded.purpose()).isEqualTo(ConfirmationTokenGenerator.Purpose.EMAIL);
    }

    @Test
    void signsThePasswordTokenWithThePasswordSecret() {
        Instant expiresAt = CLOCK.instant().plus(ConfirmationTokenGenerator.TTL);
        String token = generator.encode(7L, expiresAt, ConfirmationTokenGenerator.Purpose.PASSWORD);

        ConfirmationTokenGenerator.ConfirmationToken decoded = generator.decode(token, ConfirmationTokenGenerator.Purpose.PASSWORD);

        assertThat(decoded.claimId()).isEqualTo(7L);
        assertThat(decoded.expiresAt()).isEqualTo(expiresAt);
        assertThat(decoded.purpose()).isEqualTo(ConfirmationTokenGenerator.Purpose.PASSWORD);
        ConfirmationTokenGenerator otherPasswordKey = new ConfirmationTokenGenerator(
                SECRET, "abcdef0123456789abcdef0123456789", CLOCK);
        assertThatThrownBy(() -> otherPasswordKey.decode(token, ConfirmationTokenGenerator.Purpose.PASSWORD))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(ConfirmationTokenGenerator.TOKEN_INVALID);
        assertThat(otherPasswordKey.decode(generator.encode(7L, expiresAt)).claimId()).isEqualTo(7L);
    }

    @Test
    void keepsAnEmailTokenFromSettingThePassword() {
        String token = generator.encode(7L, CLOCK.instant().plus(ConfirmationTokenGenerator.TTL));

        assertThatThrownBy(() -> generator.decode(token, ConfirmationTokenGenerator.Purpose.PASSWORD))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(ConfirmationTokenGenerator.TOKEN_INVALID);
    }

    @Test
    void rejectsATamperedToken() {
        String token = generator.encode(7L, CLOCK.instant().plus(ConfirmationTokenGenerator.TTL));
        String tampered = token.substring(0, token.length() - 1) + (token.endsWith("a") ? "b" : "a");

        assertThatThrownBy(() -> generator.decode(tampered))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(ConfirmationTokenGenerator.TOKEN_INVALID);
    }

    @Test
    void rejectsAnExpiredToken() {
        String token = generator.encode(7L, CLOCK.instant().minusSeconds(1));

        assertThatThrownBy(() -> generator.decode(token))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(ConfirmationTokenGenerator.TOKEN_EXPIRED);
    }
}
