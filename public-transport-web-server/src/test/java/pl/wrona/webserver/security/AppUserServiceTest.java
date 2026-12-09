package pl.wrona.webserver.security;

import org.igeolab.iot.pt.server.api.model.ChangePasswordRequest;
import org.igeolab.iot.pt.server.api.model.LoginAppUserRequest;
import org.igeolab.iot.pt.server.api.model.LoginAppUserResponse;
import org.igeolab.iot.pt.server.api.model.Status;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import pl.wrona.webserver.exception.BusinessException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AppUserServiceTest {

    private final AppUserRepository appUserRepository = mock(AppUserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final AuthTokenService authTokenService = mock(AuthTokenService.class);
    private final LoginAuditService loginAuditService = mock(LoginAuditService.class);
    private final AppUserService appUserService = new AppUserService(
            appUserRepository, passwordEncoder, authTokenService, loginAuditService);

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginReadsRolesAndAgencyFromTheToken() {
        AgencyTokenPrincipal principal = AgencyTokenPrincipal.from("pwrona", List.of(
                "/agencies/NEXTSTOP/AGENCY_OWNER",
                "/agencies/NEXTSTOP/SUPER_USER"));
        when(authTokenService.issue("pwrona", "welcome1")).thenReturn(new AuthTokenService.IssuedToken("local-token", principal));

        LoginAppUserResponse response = appUserService.login(new LoginAppUserRequest().username("pwrona").password("welcome1"));

        assertThat(response.getToken()).isEqualTo("local-token");
        assertThat(response.getInstance()).isEqualTo("NEXTSTOP");
        assertThat(response.getRoles()).containsExactly("AGENCY_OWNER", "SUPER_USER");
        verify(loginAuditService).record("pwrona", "NEXTSTOP", true, true, false);
    }

    @Test
    void loginRecordsAFailedAttemptAndRethrows() {
        when(authTokenService.issue("pwrona", "wrong")).thenThrow(new BadCredentialsException("Invalid credentials"));

        assertThatThrownBy(() -> appUserService.login(new LoginAppUserRequest().username("pwrona").password("wrong")))
                .isInstanceOf(BadCredentialsException.class);

        verify(loginAuditService).record("pwrona", "NONE", false, true, false);
    }

    @Test
    void changePasswordStoresTheNewHashAfterTheCurrentPasswordMatches() {
        authenticate("pwrona");
        AppUser user = user("hash");
        when(appUserRepository.findByUsername("pwrona")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("welcome1", "hash")).thenReturn(true);
        when(passwordEncoder.encode("welcome2")).thenReturn("new-hash");

        Status status = appUserService.changePassword(new ChangePasswordRequest()
                .currentPassword("welcome1")
                .newPassword("welcome2"));

        assertThat(status.getStatus()).isEqualTo(Status.StatusEnum.SUCCESS);
        assertThat(user.getPassword()).isEqualTo("new-hash");
        verify(appUserRepository).save(user);
        verifyNoInteractions(loginAuditService);
    }

    @Test
    void changePasswordRejectsAnInvalidCurrentPassword() {
        authenticate("pwrona");
        AppUser user = user("hash");
        when(appUserRepository.findByUsername("pwrona")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> appUserService.changePassword(new ChangePasswordRequest()
                .currentPassword("wrong")
                .newPassword("welcome2")))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("exceptionCode", "ERROR:202611060001");
        verify(passwordEncoder, never()).encode("welcome2");
        verify(appUserRepository, never()).save(user);
        verifyNoInteractions(loginAuditService);
    }

    @Test
    void changePasswordRejectsANewPasswordEqualToTheCurrentOne() {
        authenticate("pwrona");
        AppUser user = user("hash");
        when(appUserRepository.findByUsername("pwrona")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("welcome1", "hash")).thenReturn(true);

        assertThatThrownBy(() -> appUserService.changePassword(new ChangePasswordRequest()
                .currentPassword("welcome1")
                .newPassword("welcome1")))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("exceptionCode", "ERROR:202611060003");
        verify(passwordEncoder, never()).encode("welcome1");
        verify(appUserRepository, never()).save(user);
        verifyNoInteractions(loginAuditService);
    }

    @Test
    void changePasswordRejectsANewPasswordOutsideThePolicy() {
        authenticate("pwrona");
        AppUser user = user("hash");
        when(appUserRepository.findByUsername("pwrona")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("welcome1", "hash")).thenReturn(true);

        assertThatThrownBy(() -> appUserService.changePassword(new ChangePasswordRequest()
                .currentPassword("welcome1")
                .newPassword("welcome")))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("exceptionCode", "ERROR:202611060004");
        verify(passwordEncoder, never()).encode("welcome");
        verifyNoInteractions(loginAuditService);
    }

    private static AppUser user(String passwordHash) {
        AppUser user = new AppUser();
        user.setUsername("pwrona");
        user.setPassword(passwordHash);
        return user;
    }

    private void authenticate(String username) {
        AgencyTokenPrincipal principal = AgencyTokenPrincipal.from(username, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, "session-token", principal.authorities()));
    }

}
