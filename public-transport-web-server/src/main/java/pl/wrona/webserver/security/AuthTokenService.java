package pl.wrona.webserver.security;

import lombok.AllArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.core.agency.AgencyEntity;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@AllArgsConstructor
public class AuthTokenService {

    private static final String AGENCY_OWNER = PreAgencyAuthorize.Role.AGENCY_OWNER.name();

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final AuthTokenProperties properties;

    @Transactional(readOnly = true)
    public IssuedToken issue(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BadCredentialsException("Invalid credentials");
        }
        AppUser user = appUserRepository.findByUsername(username)
                .filter(this::canAuthenticate)
                .filter(found -> passwordEncoder.matches(password, found.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        List<String> groups = groups(user);
        return new IssuedToken(encode(user.getUsername(), groups), AgencyTokenPrincipal.from(user.getUsername(), groups));
    }

    private boolean canAuthenticate(AppUser user) {
        return user.getPassword() != null
                && !user.getPassword().isBlank()
                && user.isEnabled()
                && user.isAccountNonLocked()
                && user.isAccountNonExpired()
                && user.isCredentialsNonExpired();
    }

    /**
     * Membership comes from {@code app_user_agency}. {@code AGENCY_OWNER} is limited to agencies this user owns.
     * Every other role on the account applies to each agency the user belongs to.
     */
    private List<String> groups(AppUser user) {
        Set<String> roleNames = new TreeSet<>();
        if (user.getAppRoles() != null) {
            user.getAppRoles().stream()
                    .map(AppRole::getAuthority)
                    .filter(this::canonical)
                    .forEach(roleNames::add);
        }
        Set<String> groups = new TreeSet<>();
        if (user.getAgencies() != null) {
            for (AgencyEntity agency : user.getAgencies()) {
                if (agency.getAgencyCode() == null || agency.getAgencyCode().isBlank()) {
                    continue;
                }
                String code = agency.getAgencyCode();
                groups.add("/agencies/" + code);
                if (owns(agency, user)) {
                    groups.add("/agencies/" + code + "/" + AGENCY_OWNER);
                }
                for (String role : roleNames) {
                    if (AGENCY_OWNER.equals(role)) {
                        continue;
                    }
                    groups.add("/agencies/" + code + "/" + role);
                }
            }
        }
        return List.copyOf(groups);
    }

    private boolean canonical(String role) {
        if (role == null) {
            return false;
        }
        for (PreAgencyAuthorize.Role known : PreAgencyAuthorize.Role.values()) {
            if (known.name().equals(role)) {
                return true;
            }
        }
        return false;
    }

    private static boolean owns(AgencyEntity agency, AppUser user) {
        AppUser owner = agency.getAppUser();
        if (owner == null) {
            return false;
        }
        if (user.getId() != null && owner.getId() != null) {
            return user.getId().equals(owner.getId());
        }
        return user.getUsername() != null && user.getUsername().equals(owner.getUsername());
    }

    private String encode(String username, List<String> groups) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plus(properties.ttl()))
                .claim("preferred_username", username)
                .claim("groups", groups)
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public record IssuedToken(String token, AgencyTokenPrincipal principal) {
    }
}
