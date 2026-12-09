package pl.wrona.webserver.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import pl.wrona.webserver.core.agency.AgencyEntity;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthTokenServiceTest {

    private static final String SEED_HASH = "$2a$10$yPoPJ9H4MAm5PP/.hIU/uebkqnFMiTGHb3/I.AMqpkDILHdwxi456";
    private static final AuthTokenProperties PROPERTIES = new AuthTokenProperties(
            "0123456789abcdef0123456789abcdef",
            "public-transport",
            Duration.ofHours(10));

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtDecoder decoder = AuthTokens.decoder(PROPERTIES);
    private final AuthTokenService authTokenService = new AuthTokenService(
            users, passwordEncoder, AuthTokens.encoder(PROPERTIES), PROPERTIES);

    @Test
    void seedPasswordHashMatchesWelcome1() {
        assertThat(passwordEncoder.matches("welcome1", SEED_HASH)).isTrue();
    }

    @Test
    void issuesATokenFromThePasswordHashAndAgencyMembership() {
        AppUser owner = account(1L, "pwrona", SEED_HASH, "SUPER_USER", "AGENCY_OWNER");
        AppUser other = account(2L, "jan", SEED_HASH, "AGENCY_OWNER");
        AgencyEntity nextstop = agency("NEXTSTOP", owner);
        AgencyEntity neobus = agency("NEOBUS", other);
        owner.setAgencies(Set.of(nextstop, neobus));
        when(users.findByUsername("pwrona")).thenReturn(Optional.of(owner));

        AuthTokenService.IssuedToken issued = authTokenService.issue("pwrona", "welcome1");

        assertThat(issued.principal().primaryAgencyCode()).contains("NEXTSTOP");
        assertThat(issued.principal().hasRole("NEXTSTOP", "AGENCY_OWNER")).isTrue();
        assertThat(issued.principal().hasRole("NEXTSTOP", "SUPER_USER")).isTrue();
        assertThat(issued.principal().hasRole("NEOBUS", "SUPER_USER")).isTrue();
        assertThat(issued.principal().hasRole("NEOBUS", "AGENCY_OWNER")).isFalse();
        Jwt jwt = decoder.decode(issued.token());
        AgencyTokenPrincipal fromToken = AgencyTokenPrincipal.from(jwt);
        assertThat(fromToken.roles()).containsExactly("AGENCY_OWNER", "SUPER_USER");
        assertThat(fromToken.primaryAgencyCode()).contains("NEXTSTOP");
    }

    @Test
    void copiesAPlannerRoleOntoEveryAgencyTheUserBelongsTo() {
        AppUser planner = account(3L, "anna", SEED_HASH, "PLANNER");
        planner.setAgencies(Set.of(agency("NEOBUS", account(2L, "jan", SEED_HASH, "AGENCY_OWNER"))));
        when(users.findByUsername("anna")).thenReturn(Optional.of(planner));

        AuthTokenService.IssuedToken issued = authTokenService.issue("anna", "welcome1");

        assertThat(issued.principal().hasAgency("NEOBUS")).isTrue();
        assertThat(issued.principal().hasRole("NEOBUS", "PLANNER")).isTrue();
        assertThat(issued.principal().hasRole("NEOBUS", "AGENCY_OWNER")).isFalse();
    }

    @Test
    void rejectsAWrongPassword() {
        when(users.findByUsername("pwrona")).thenReturn(Optional.of(account(1L, "pwrona", SEED_HASH, "SUPER_USER")));

        assertThatThrownBy(() -> authTokenService.issue("pwrona", "wrong"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsADisabledAccount() {
        AppUser user = account(1L, "pwrona", SEED_HASH, "SUPER_USER");
        user.setEnabled(false);
        when(users.findByUsername("pwrona")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authTokenService.issue("pwrona", "welcome1"))
                .isInstanceOf(BadCredentialsException.class);
    }

    private static AppUser account(Long id, String username, String password, String... roles) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setUsername(username);
        user.setPassword(password);
        user.setEnabled(true);
        user.setAccountNonLocked(true);
        user.setAccountNonExpired(true);
        user.setCredentialsNonExpired(true);
        user.setAppRoles(Set.of(roles).stream().map(AuthTokenServiceTest::role).collect(java.util.stream.Collectors.toSet()));
        return user;
    }

    private static AppRole role(String name) {
        AppRole role = new AppRole();
        role.setRole(name);
        return role;
    }

    private static AgencyEntity agency(String code, AppUser owner) {
        AgencyEntity agency = new AgencyEntity();
        agency.setAgencyCode(code);
        agency.setAppUser(owner);
        return agency;
    }
}
