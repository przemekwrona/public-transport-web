package pl.wrona.webserver.bussiness.registration.password;

import org.igeolab.iot.pt.server.api.model.Status;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import pl.wrona.webserver.bussiness.admin.profile.creator.ProfileCreatorAppRolesRepository;
import pl.wrona.webserver.bussiness.admin.profile.creator.ProfileCreatorAppUserRepository;
import pl.wrona.webserver.bussiness.admin.user.creator.UserCreatedEvent;
import pl.wrona.webserver.bussiness.admin.user.creator.UserCreatorAppRolesRepository;
import pl.wrona.webserver.bussiness.registration.creator.ConfirmationTokenGenerator;
import pl.wrona.webserver.core.AgencyRepository;
import pl.wrona.webserver.exception.BusinessException;
import pl.wrona.webserver.security.AppRole;
import pl.wrona.webserver.security.AppUser;
import pl.wrona.webserver.security.AppUserRepository;
import pl.wrona.webserver.security.RegisterAccountClaimEntity;
import pl.wrona.webserver.security.RegisterAccountClaimRepository;
import pl.wrona.webserver.security.keycloak.KeycloakAgencyProvisioner;
import pl.wrona.webserver.security.keycloak.KeycloakUserProvisioner;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegisterAccountActivationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-28T12:00:00Z"), ZoneOffset.UTC);
    private static final Instant EXPIRES_AT = CLOCK.instant().plus(ConfirmationTokenGenerator.TTL);
    private static final ConfirmationTokenGenerator.ConfirmationToken EMAIL_TOKEN =
            new ConfirmationTokenGenerator.ConfirmationToken(7L, EXPIRES_AT, ConfirmationTokenGenerator.Purpose.EMAIL);
    private static final ConfirmationTokenGenerator.ConfirmationToken PASSWORD_TOKEN =
            new ConfirmationTokenGenerator.ConfirmationToken(7L, EXPIRES_AT, ConfirmationTokenGenerator.Purpose.PASSWORD);

    private final ConfirmationTokenGenerator tokens = mock(ConfirmationTokenGenerator.class);
    private final RegisterAccountClaimRepository claims = mock(RegisterAccountClaimRepository.class);
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final AgencyRepository agencies = mock(AgencyRepository.class);
    private final UserCreatorAppRolesRepository ownerRoles = mock(UserCreatorAppRolesRepository.class);
    private final ProfileCreatorAppRolesRepository superRoles = mock(ProfileCreatorAppRolesRepository.class);
    private final ProfileCreatorAppUserRepository superUsers = mock(ProfileCreatorAppUserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final KeycloakUserProvisioner keycloakUsers = mock(KeycloakUserProvisioner.class);
    private final KeycloakAgencyProvisioner keycloakAgencies = mock(KeycloakAgencyProvisioner.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RegisterAccountActivationService service = new RegisterAccountActivationService(
            tokens, claims, users, agencies, ownerRoles, superRoles, superUsers,
            passwordEncoder, keycloakUsers, keycloakAgencies, events, CLOCK);

    @Test
    void exchangesTheEmailTokenForAPasswordToken() {
        when(tokens.decode("email-token", ConfirmationTokenGenerator.Purpose.EMAIL)).thenReturn(EMAIL_TOKEN);
        when(claims.findById(7L)).thenReturn(Optional.of(claim()));
        when(tokens.encode(7L, EXPIRES_AT, ConfirmationTokenGenerator.Purpose.PASSWORD)).thenReturn("password-token");

        assertThat(service.confirm("email-token")).isEqualTo("password-token");
    }

    @Test
    void createsTheAgencyOwnerFromThePasswordToken() {
        RegisterAccountClaimEntity claim = claim();
        AppRole ownerRole = new AppRole();
        ownerRole.setRole("AGENCY_OWNER");
        when(tokens.decode("password-token", ConfirmationTokenGenerator.Purpose.PASSWORD)).thenReturn(PASSWORD_TOKEN);
        when(claims.findById(7L)).thenReturn(Optional.of(claim));
        when(ownerRoles.findAllByRoleIsIn(Set.of("AGENCY_OWNER"))).thenReturn(Set.of(ownerRole));
        when(superRoles.findAllByRoleIsIn(Set.of("SUPER_USER"))).thenReturn(Set.of());
        when(passwordEncoder.encode("Haslo1234")).thenReturn("hash");
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Status status = service.setPassword("password-token", "Haslo1234", "Haslo1234");

        assertThat(status.getStatus()).isEqualTo(Status.StatusEnum.CREATED);
        verify(users).save(org.mockito.ArgumentMatchers.argThat(user ->
                user.getUsername().equals("biuro@gmina.pl")
                        && user.getEmail().equals("biuro@gmina.pl")
                        && user.getPassword().equals("hash")
                        && user.getAppRoles().equals(Set.of(ownerRole))
                        && user.isEnabled()));
        verify(agencies).save(org.mockito.ArgumentMatchers.argThat(agency ->
                agency.getAgencyCode().equals("PL1234567890")
                        && agency.getAgencyName().equals("Gmina Przykład")
                        && agency.getTexNumber().equals("1234567890")
                        && agency.getTaxCountryCode().equals("pl")
                        && agency.getPhoneDialCode().equals("+48")
                        && agency.getAgencyPhone().equals("123456789")
                        && agency.getAppUser().getUsername().equals("biuro@gmina.pl")));
        org.mockito.InOrder keycloak = inOrder(keycloakUsers, keycloakAgencies);
        keycloak.verify(keycloakUsers).ensureUser("biuro@gmina.pl", "biuro@gmina.pl", "Haslo1234");
        keycloak.verify(keycloakAgencies).createAgency(eq("PL1234567890"), eq("biuro@gmina.pl"), eq(Set.of()));
        verify(claims).save(claim);
        assertThat(claim.isAgencyRegistered()).isTrue();
        verify(events).publishEvent(new UserCreatedEvent("biuro@gmina.pl", "biuro@gmina.pl"));
        verify(claims, never()).delete(any());
    }

    @Test
    void rejectsAPasswordThatDoesNotMatch() {
        when(tokens.decode("password-token", ConfirmationTokenGenerator.Purpose.PASSWORD)).thenReturn(PASSWORD_TOKEN);
        when(claims.findById(7L)).thenReturn(Optional.of(claim()));

        assertThatThrownBy(() -> service.setPassword("password-token", "Haslo1234", "Haslo1235"))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RegisterAccountActivationService.PASSWORD_MISMATCH);
        verify(users, never()).save(any());
        verify(claims, never()).save(any());
        verify(events, never()).publishEvent(any());
        verify(claims, never()).delete(any());
    }

    @Test
    void keepsARegisteredClaimFromCreatingAnotherAgency() {
        RegisterAccountClaimEntity claim = claim();
        claim.setAgencyRegistered(true);
        when(tokens.decode("password-token", ConfirmationTokenGenerator.Purpose.PASSWORD)).thenReturn(PASSWORD_TOKEN);
        when(claims.findById(7L)).thenReturn(Optional.of(claim));

        assertThatThrownBy(() -> service.setPassword("password-token", "Haslo1234", "Haslo1234"))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(ConfirmationTokenGenerator.TOKEN_INVALID);
        verify(users, never()).save(any());
        verify(agencies, never()).save(any());
        verify(events, never()).publishEvent(any());
    }

    private static RegisterAccountClaimEntity claim() {
        return RegisterAccountClaimEntity.builder()
                .id(7L)
                .entityName("Gmina Przykład")
                .countryCode("pl")
                .taxNumber("1234567890")
                .email("biuro@gmina.pl")
                .emailDomain("gmina.pl")
                .phoneDialCode("+48")
                .phone("123456789")
                .busLineCount(12)
                .createdAt(LocalDateTime.of(2026, 11, 28, 12, 0))
                .ipAddress("203.0.113.10")
                .build();
    }
}
