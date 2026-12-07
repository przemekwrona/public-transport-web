package pl.wrona.webserver.bussiness.registration.password;

import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.model.Status;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.bussiness.admin.profile.creator.ProfileCreatorAppRolesRepository;
import pl.wrona.webserver.bussiness.admin.profile.creator.ProfileCreatorAppUserRepository;
import pl.wrona.webserver.bussiness.admin.user.creator.UserCreatedEvent;
import pl.wrona.webserver.bussiness.admin.user.creator.UserCreatorAppRolesRepository;
import pl.wrona.webserver.bussiness.registration.creator.ConfirmationTokenGenerator;
import pl.wrona.webserver.bussiness.registration.creator.ConfirmationTokenGenerator.Purpose;
import pl.wrona.webserver.core.AgencyRepository;
import pl.wrona.webserver.core.agency.AgencyEntity;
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
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class RegisterAccountActivationService {

    static final String PASSWORD_REQUIRED = "ERROR:202611281246";
    static final String PASSWORD_INVALID = "ERROR:202611281247";
    static final String PASSWORD_MISMATCH = "ERROR:202611281248";
    static final String AGENCY_EXISTS = "ERROR:202611281249";
    static final String EMAIL_TAKEN = "ERROR:202611221640";

    private static final int MAX_AGENCY_CODE_LENGTH = 15;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 72;
    private static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,72}$");
    private static final String AGENCY_OWNER = "AGENCY_OWNER";
    private static final String SUPER_USER = "SUPER_USER";

    private final ConfirmationTokenGenerator confirmationTokenGenerator;
    private final RegisterAccountClaimRepository registerAccountClaimRepository;
    private final AppUserRepository appUserRepository;
    private final AgencyRepository agencyRepository;
    private final UserCreatorAppRolesRepository userCreatorAppRolesRepository;
    private final ProfileCreatorAppRolesRepository profileCreatorAppRolesRepository;
    private final ProfileCreatorAppUserRepository profileCreatorAppUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final KeycloakUserProvisioner keycloakUserProvisioner;
    private final KeycloakAgencyProvisioner keycloakAgencyProvisioner;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public String confirm(String emailToken) {
        ConfirmationTokenGenerator.ConfirmationToken token = confirmationTokenGenerator.decode(emailToken, Purpose.EMAIL);
        RegisterAccountClaimEntity claim = registerAccountClaimRepository.findById(token.claimId())
                .filter(found -> !found.isAgencyRegistered())
                .orElseThrow(() -> new BusinessException(ConfirmationTokenGenerator.TOKEN_INVALID, "Confirmation token is invalid"));
        Instant expiresAt = Instant.now(clock).plus(ConfirmationTokenGenerator.TTL);
        return confirmationTokenGenerator.encode(claim.getId(), expiresAt, Purpose.PASSWORD);
    }

    @Transactional
    public Status setPassword(String passwordToken, String password, String repeatedPassword) {
        ConfirmationTokenGenerator.ConfirmationToken token = confirmationTokenGenerator.decode(passwordToken, Purpose.PASSWORD);
        password(password, repeatedPassword);
        RegisterAccountClaimEntity claim = registerAccountClaimRepository.findById(token.claimId())
                .filter(found -> !found.isAgencyRegistered())
                .orElseThrow(() -> new BusinessException(ConfirmationTokenGenerator.TOKEN_INVALID, "Confirmation token is invalid"));
        String email = claim.getEmail();
        if (appUserRepository.existsByEmailIgnoreCase(email) || appUserRepository.findByUsername(email).isPresent()) {
            throw new BusinessException(EMAIL_TAKEN, "An account with this email already exists");
        }
        String agencyCode = agencyCode(claim.getCountryCode(), claim.getTaxNumber());
        if (agencyRepository.existsByAgencyCode(agencyCode)) {
            throw new BusinessException(AGENCY_EXISTS, "An agency for this tax number already exists");
        }

        Set<AppRole> ownerRoles = userCreatorAppRolesRepository.findAllByRoleIsIn(Set.of(AGENCY_OWNER));
        if (ownerRoles.isEmpty()) {
            throw new IllegalStateException("AGENCY_OWNER role is missing");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        AppUser owner = new AppUser();
        owner.setUsername(email);
        owner.setEmail(email);
        owner.setPassword(passwordEncoder.encode(password));
        owner.setCreatedAt(now);
        owner.setUpdatedAt(now);
        owner.setAppRoles(ownerRoles);
        owner.setAccountNonExpired(true);
        owner.setAccountNonLocked(true);
        owner.setCredentialsNonExpired(true);
        owner.setEnabled(true);
        AppUser savedOwner = appUserRepository.save(owner);

        Set<AppUser> superUsers = superUsers();
        Set<AppUser> visibleTo = new HashSet<>(superUsers);
        visibleTo.add(savedOwner);

        AgencyEntity agency = new AgencyEntity();
        agency.setAgencyCode(agencyCode);
        agency.setAgencyName(claim.getEntityName());
        agency.setTexNumber(claim.getTaxNumber());
        agency.setTaxCountryCode(claim.getCountryCode());
        agency.setPhoneDialCode(claim.getPhoneDialCode());
        if (claim.getPhone() != null && !claim.getPhone().isBlank()) {
            agency.setAgencyPhone(claim.getPhone());
        }
        agency.setAppUser(savedOwner);
        agency.setUsers(visibleTo);
        agency.setCreatedAt(now);
        agency.setUpdatedAt(now);
        agencyRepository.save(agency);

        keycloakUserProvisioner.ensureUser(savedOwner.getUsername(), savedOwner.getEmail(), password);
        keycloakAgencyProvisioner.createAgency(
                agencyCode,
                savedOwner.getUsername(),
                superUsers.stream().map(AppUser::getUsername).collect(Collectors.toSet()));
        claim.setAgencyRegistered(true);
        registerAccountClaimRepository.save(claim);
        eventPublisher.publishEvent(new UserCreatedEvent(savedOwner.getUsername(), savedOwner.getEmail()));

        return new Status().status(Status.StatusEnum.CREATED);
    }

    private Set<AppUser> superUsers() {
        Set<AppRole> roles = profileCreatorAppRolesRepository.findAllByRoleIsIn(Set.of(SUPER_USER));
        if (roles.isEmpty()) {
            return Set.of();
        }
        return profileCreatorAppUserRepository.findByAppRolesIsIn(roles);
    }

    private static String agencyCode(String countryCode, String taxNumber) {
        String code = (countryCode + taxNumber).toUpperCase(Locale.ROOT);
        return code.length() > MAX_AGENCY_CODE_LENGTH ? code.substring(0, MAX_AGENCY_CODE_LENGTH) : code;
    }

    private static void password(String password, String repeatedPassword) {
        if (password == null || password.isEmpty()) {
            throw new BusinessException(PASSWORD_REQUIRED, "Password is required");
        }
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH || !PASSWORD.matcher(password).matches()) {
            throw new BusinessException(PASSWORD_INVALID, "Password must have 8 to 72 characters, a letter, and a digit");
        }
        if (!password.equals(repeatedPassword)) {
            throw new BusinessException(PASSWORD_MISMATCH, "Passwords do not match");
        }
    }
}
