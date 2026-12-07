package pl.wrona.webserver.bussiness.registration.creator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pl.wrona.webserver.exception.BusinessException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

@Component
public class ConfirmationTokenGenerator {

    public static final Duration TTL = Duration.ofMinutes(10);
    public static final String TOKEN_INVALID = "ERROR:202611272330";
    public static final String TOKEN_EXPIRED = "ERROR:202611272331";

    private static final String HMAC = "HmacSHA256";
    private static final int MINIMUM_SECRET_BYTES = 32;

    private final SecretKeySpec confirmationKey;
    private final SecretKeySpec passwordKey;
    private final Clock clock;

    public ConfirmationTokenGenerator(
            @Value("${registration.confirmation-token-secret}") String confirmationSecret,
            @Value("${registration.password-token-secret}") String passwordSecret,
            Clock clock) {
        this.confirmationKey = key(confirmationSecret, "Confirmation token secret");
        this.passwordKey = key(passwordSecret, "Password token secret");
        this.clock = clock;
    }

    public String encode(long claimId, Instant expiresAt) {
        return encode(claimId, expiresAt, Purpose.EMAIL);
    }

    public String encode(long claimId, Instant expiresAt, Purpose purpose) {
        String payload = claimId + "." + expiresAt.getEpochSecond() + "." + purpose.name().toLowerCase(Locale.ROOT);
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encodedPayload + "." + signature(encodedPayload, key(purpose));
    }

    public ConfirmationToken decode(String token, Purpose purpose) {
        ConfirmationToken decoded = decode(token);
        if (decoded.purpose() != purpose) {
            throw invalid();
        }
        return decoded;
    }

    public ConfirmationToken decode(String token) {
        int separator = token == null ? -1 : token.lastIndexOf('.');
        if (separator <= 0 || separator == token.length() - 1) {
            throw invalid();
        }
        String encodedPayload = token.substring(0, separator);
        Purpose signedPurpose = purpose(encodedPayload);
        byte[] actualSignature = decodeSignature(token.substring(separator + 1));
        if (actualSignature == null || !MessageDigest.isEqual(sign(encodedPayload, key(signedPurpose)), actualSignature)) {
            throw invalid();
        }
        String payload = new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8);
        int dot = payload.indexOf('.');
        if (dot <= 0 || dot == payload.length() - 1) {
            throw invalid();
        }
        int purposeDot = payload.indexOf('.', dot + 1);
        long claimId;
        long expiresAtEpoch;
        Purpose purpose;
        try {
            claimId = Long.parseLong(payload.substring(0, dot));
            if (purposeDot < 0) {
                expiresAtEpoch = Long.parseLong(payload.substring(dot + 1));
                purpose = Purpose.EMAIL;
            } else {
                expiresAtEpoch = Long.parseLong(payload.substring(dot + 1, purposeDot));
                purpose = Purpose.valueOf(payload.substring(purposeDot + 1).toUpperCase(Locale.ROOT));
            }
        } catch (IllegalArgumentException exception) {
            throw invalid();
        }
        if (claimId < 1) {
            throw invalid();
        }
        Instant expiresAt = Instant.ofEpochSecond(expiresAtEpoch);
        if (!expiresAt.isAfter(Instant.now(clock))) {
            throw new BusinessException(TOKEN_EXPIRED, "Confirmation token has expired");
        }
        return new ConfirmationToken(claimId, expiresAt, purpose);
    }

    private byte[] decodeSignature(String signature) {
        try {
            return Base64.getUrlDecoder().decode(signature);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private SecretKeySpec key(Purpose purpose) {
        return purpose == Purpose.PASSWORD ? passwordKey : confirmationKey;
    }

    private Purpose purpose(String encodedPayload) {
        try {
            String payload = new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8);
            int dot = payload.indexOf('.');
            int purposeDot = dot < 0 ? -1 : payload.indexOf('.', dot + 1);
            if (purposeDot < 0) {
                return Purpose.EMAIL;
            }
            return Purpose.valueOf(payload.substring(purposeDot + 1).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw invalid();
        }
    }

    private String signature(String encodedPayload, SecretKeySpec key) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(sign(encodedPayload, key));
    }

    private byte[] sign(String encodedPayload, SecretKeySpec key) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(key);
            return mac.doFinal(encodedPayload.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not sign the confirmation token", exception);
        }
    }

    private static SecretKeySpec key(String secret, String name) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < MINIMUM_SECRET_BYTES) {
            throw new IllegalStateException(name + " must have at least " + MINIMUM_SECRET_BYTES + " bytes");
        }
        return new SecretKeySpec(key, HMAC);
    }

    private static BusinessException invalid() {
        return new BusinessException(TOKEN_INVALID, "Confirmation token is invalid");
    }

    public enum Purpose {
        EMAIL,
        PASSWORD
    }

    public record ConfirmationToken(long claimId, Instant expiresAt, Purpose purpose) {
    }
}
