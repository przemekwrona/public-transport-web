package pl.wrona.webserver.security.keycloak;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import pl.wrona.webserver.exception.BusinessException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class KeycloakUserProvisioner {

    private static final String USER_EXISTS = "ERROR:202610240030";
    private static final String USER_MISSING = "ERROR:202610240300";
    private static final int USER_VISIBLE_ATTEMPTS = 10;
    private static final Duration USER_VISIBLE_PAUSE = Duration.ofMillis(50);

    private final KeycloakAdminApi keycloakAdminApi;

    KeycloakUserProvisioner(KeycloakAdminApi keycloakAdminApi) {
        this.keycloakAdminApi = keycloakAdminApi;
    }

    public void createUser(String username, String email, String password) {
        createUser(keycloakAdminApi.accessToken(), username, email, password);
    }

    public void ensureUser(String username, String email, String password) {
        if (findUserId(username).isPresent()) {
            return;
        }
        try {
            createUser(username, email, password);
        } catch (BusinessException exception) {
            if (!USER_EXISTS.equals(exception.getExceptionCode())) {
                throw exception;
            }
        }
        awaitUser(username);
    }

    private void createUser(String accessToken, String username, String email, String password) {
        try {
            keycloakAdminApi.post(accessToken, keycloakAdminApi.admin("/users"), userRepresentation(username, email, password));
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 409) {
                throw new BusinessException(USER_EXISTS, "User already exists in Keycloak");
            }
            throw new IllegalStateException("Keycloak user provisioning failed with HTTP " + exception.getStatusCode().value(), exception);
        }
    }

    public void changePassword(String username, String newPassword) {
        String accessToken = keycloakAdminApi.accessToken();
        String userId = userId(accessToken, username)
                .orElseThrow(() -> new BusinessException(USER_MISSING, "User " + username + " does not exist in Keycloak"));
        try {
            keycloakAdminApi.put(accessToken, keycloakAdminApi.admin("/users/" + userId + "/reset-password"), Map.of(
                    "type", "password",
                    "value", newPassword,
                    "temporary", false));
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 400) {
                throw new BusinessException("ERROR:202611060004", "New password was rejected");
            }
            throw new IllegalStateException("Keycloak password change failed with HTTP " + exception.getStatusCode().value(), exception);
        }
    }

    private Optional<String> findUserId(String username) {
        return userId(keycloakAdminApi.accessToken(), username);
    }

    private void awaitUser(String username) {
        for (int attempt = 0; attempt < USER_VISIBLE_ATTEMPTS; attempt++) {
            if (findUserId(username).isPresent()) {
                return;
            }
            if (attempt < USER_VISIBLE_ATTEMPTS - 1) {
                pause();
            }
        }
        throw new BusinessException(USER_MISSING, "User " + username + " does not exist in Keycloak");
    }

    private static void pause() {
        try {
            Thread.sleep(USER_VISIBLE_PAUSE.toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the Keycloak user", exception);
        }
    }

    private Optional<String> userId(String accessToken, String username) {
        List<Map<String, Object>> users = keycloakAdminApi.get(accessToken, keycloakAdminApi.usersByUsername(username), KeycloakAdminApi.LIST);
        if (users != null) {
            for (Map<String, Object> user : users) {
                if (username.equals(user.get("username")) && user.get("id") instanceof String id && !id.isBlank()) {
                    return Optional.of(id);
                }
            }
        }
        return Optional.empty();
    }

    private Map<String, Object> userRepresentation(String username, String email, String password) {
        return Map.of(
                "username", username,
                "email", email,
                "enabled", true,
                "emailVerified", true,
                "credentials", List.of(Map.of(
                        "type", "password",
                        "value", password,
                        "temporary", false)));
    }

}
