package pl.wrona.webserver.security.keycloak;

import java.net.URI;

/**
 * Port 8443 is the Keycloak admin console. The process calls the frontend
 * address from the issuer instead, which is the one nginx publishes.
 */
final class KeycloakRealmAddress {

    static final String CERTS_SUFFIX = "/protocol/openid-connect/certs";
    private static final int ADMIN_PORT = 8443;

    private KeycloakRealmAddress() {
    }

    static String realmBase(String issuerUri, String jwkSetUri) {
        if (jwkSetUri == null || !jwkSetUri.endsWith(CERTS_SUFFIX)) {
            throw new IllegalStateException("spring.security.oauth2.resourceserver.jwt.jwk-set-uri must end with " + CERTS_SUFFIX);
        }
        String fromCertificates = jwkSetUri.substring(0, jwkSetUri.length() - CERTS_SUFFIX.length());
        if (!adminPort(fromCertificates)) {
            return fromCertificates;
        }
        if (issuerUri != null && !issuerUri.isBlank() && !adminPort(issuerUri)) {
            return stripTrailingSlash(issuerUri);
        }
        return frontendOf(fromCertificates);
    }

    private static boolean adminPort(String uri) {
        return URI.create(uri).getPort() == ADMIN_PORT;
    }

    private static String stripTrailingSlash(String uri) {
        return uri.endsWith("/") ? uri.substring(0, uri.length() - 1) : uri;
    }

    private static String frontendOf(String realmBase) {
        URI uri = URI.create(realmBase);
        String path = uri.getRawPath() == null ? "" : uri.getRawPath();
        return "http://" + uri.getHost() + path;
    }

}
