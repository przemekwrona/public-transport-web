package pl.wrona.webserver.security;

import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.model.ChangePasswordRequest;
import org.igeolab.iot.pt.server.api.model.LoginAppUserRequest;
import org.igeolab.iot.pt.server.api.model.LoginAppUserResponse;
import org.igeolab.iot.pt.server.api.model.Status;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.exception.BusinessException;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

@Service
@AllArgsConstructor
public class AppUserService {

    private static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,72}$");

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService authTokenService;
    private final LoginAuditService loginAuditService;

    public LoginAppUserResponse login(LoginAppUserRequest loginAppUserRequest) {
        String username = loginAppUserRequest.getUsername();
        AuthTokenService.IssuedToken issued;
        try {
            issued = authTokenService.issue(username, loginAppUserRequest.getPassword());
        } catch (RuntimeException exception) {
            loginAuditService.record(username, "NONE", false, true, false);
            throw exception;
        }
        AgencyTokenPrincipal principal = issued.principal();
        String agencyCode = principal.primaryAgencyCode().orElse("NONE");
        loginAuditService.record(username, agencyCode, true, true, false);

        return new LoginAppUserResponse()
                .token(issued.token())
                .roles(principal.roles())
                .instance(agencyCode);
    }

    @Transactional
    public Status changePassword(ChangePasswordRequest request) {
        String currentPassword = request.getCurrentPassword();
        String newPassword = request.getNewPassword();
        if (currentPassword == null || currentPassword.isBlank() || newPassword == null || newPassword.isBlank()) {
            throw new BusinessException("ERROR:202611060002", "Password is required");
        }
        String username = currentUsername();
        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("ERROR:202611060005", "Signed-in user is missing"));
        if (user.getPassword() == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BusinessException("ERROR:202611060001", "Current password is invalid");
        }
        if (currentPassword.equals(newPassword)) {
            throw new BusinessException("ERROR:202611060003", "New password must differ from the current password");
        }
        if (!PASSWORD.matcher(newPassword).matches()) {
            throw new BusinessException("ERROR:202611060004", "New password was rejected");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        appUserRepository.save(user);
        return new Status().status(Status.StatusEnum.SUCCESS);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AgencyTokenPrincipal principal) {
            return principal.username();
        }
        throw new BusinessException("ERROR:202611060005", "Signed-in user is missing");
    }

}
