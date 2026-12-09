package pl.wrona.webserver.security.keycloak;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRealmAddressTest {

    @Test
    void keepsTheCertificateHostWhenItIsNotTheAdminPort() {
        String base = KeycloakRealmAddress.realmBase(
                "http://localhost:8081/realms/public-transport",
                "http://keycloak:8080/realms/public-transport/protocol/openid-connect/certs");

        assertThat(base).isEqualTo("http://keycloak:8080/realms/public-transport");
    }

    @Test
    void usesTheIssuerWhenTheCertificateUrlIsTheAdminConsole() {
        String base = KeycloakRealmAddress.realmBase(
                "http://10.114.16.5/realms/public-transport/",
                "https://10.114.16.5:8443/realms/public-transport/protocol/openid-connect/certs");

        assertThat(base).isEqualTo("http://10.114.16.5/realms/public-transport");
    }

    @Test
    void dropsTheAdminPortWhenTheIssuerUsesItToo() {
        String base = KeycloakRealmAddress.realmBase(
                "https://10.114.16.5:8443/realms/public-transport",
                "https://10.114.16.5:8443/realms/public-transport/protocol/openid-connect/certs");

        assertThat(base).isEqualTo("http://10.114.16.5/realms/public-transport");
    }

}
