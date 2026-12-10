package pl.wrona.webserver.bussiness.registration.creator;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.igeolab.iot.pt.server.api.model.RegisterAccountClaimRequest;
import org.igeolab.iot.pt.server.api.model.Status;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.exception.BusinessException;
import pl.wrona.webserver.security.AppUserRepository;
import pl.wrona.webserver.security.RegisterAccountClaimEntity;
import pl.wrona.webserver.security.RegisterAccountClaimRepository;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

@Slf4j
@Service
@AllArgsConstructor
public class RegisterAccountClaimCreatorService {

    static final String TAX_NUMBER_REQUIRED = "ERROR:202611221632";
    static final String TAX_NUMBER_INVALID = "ERROR:202611221633";
    static final String EMAIL_INVALID = "ERROR:202611221635";
    static final String EMAIL_TAKEN = "ERROR:202611221640";
    static final String EMAIL_PENDING = "ERROR:202611221641";
    static final String TAX_NUMBER_PENDING = "ERROR:202611221642";

    private static final int TAX_NUMBER_LENGTH = 10;
    private static final String POLAND = "pl";
    private static final Pattern POLISH_TAX_NUMBER = Pattern.compile("^[0-9]{10}$");
    private static final Pattern TAX_NUMBER = Pattern.compile("^[A-Za-z0-9]{1,10}$");

    private final AppUserRepository appUserRepository;
    private final RegisterAccountClaimRepository registerAccountClaimRepository;
    private final ConfirmationTokenGenerator confirmationTokenGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final DateTimeProvider dateTimeProvider;
    private final RecaptchaVerificationService recaptchaVerificationService;

    @Transactional
    public Status register(RegisterAccountClaimRequest request, String ipAddress) {
        recaptchaVerificationService.verify(request.getCaptchaToken(), ipAddress);
        if (filled(request.getWebsite())) {
            log.warn("Rejected a registration from {} because the website field was filled", ipAddress);
            return new Status().status(Status.StatusEnum.CREATED);
        }
        String taxNumber = taxNumber(request.getCountryCode(), request.getTaxNumber());
        String emailDomain = emailDomain(request.getEmail());

        LocalDateTime createdAt = dateTimeProvider.now();
        LocalDateTime pendingAfter = createdAt.minus(ConfirmationTokenGenerator.TTL);
        if (appUserRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new BusinessException(EMAIL_TAKEN, "An account with this email already exists");
        }
        if (registerAccountClaimRepository.existsByEmailIgnoreCaseAndAgencyRegisteredFalseAndCreatedAtAfter(request.getEmail(), pendingAfter)) {
            throw new BusinessException(EMAIL_PENDING, "A confirmation for this email is already waiting");
        }
        if (registerAccountClaimRepository.existsByCountryCodeAndTaxNumberAndAgencyRegisteredFalseAndCreatedAtAfter(request.getCountryCode(), taxNumber, pendingAfter)) {
            throw new BusinessException(TAX_NUMBER_PENDING, "A confirmation for this tax number is already waiting");
        }

        RegisterAccountClaimEntity claim = registerAccountClaimRepository.save(RegisterAccountClaimEntity.builder()
                .entityName(request.getEntityName())
                .countryCode(request.getCountryCode())
                .taxNumber(taxNumber)
                .email(request.getEmail())
                .emailDomain(emailDomain)
                .phoneDialCode(request.getPhoneDialCode())
                .phone(request.getPhone())
                .busLineCount(request.getBusLineCount())
                .createdAt(createdAt)
                .ipAddress(ipAddress)
                .build());
        LocalDateTime expiresAt = createdAt.plus(ConfirmationTokenGenerator.TTL);
        String token = confirmationTokenGenerator.encode(claim.getId(), dateTimeProvider.toInstant(expiresAt));
        eventPublisher.publishEvent(new RegisterAccountConfirmationRequestedEvent(
                claim.getEmail(),
                claim.getEntityName(),
                token,
                expiresAt));

        return new Status().status(Status.StatusEnum.CREATED);
    }

    private static boolean filled(String value) {
        return value != null && !value.isBlank();
    }

    private static String taxNumber(String countryCode, String value) {
        String taxNumber = value == null ? "" : value.replace(" ", "").strip();
        if (taxNumber.isEmpty()) {
            throw new BusinessException(TAX_NUMBER_REQUIRED, "Tax number is required");
        }
        if (POLAND.equals(countryCode)) {
            if (!POLISH_TAX_NUMBER.matcher(taxNumber).matches()) {
                throw new BusinessException(TAX_NUMBER_INVALID, "Polish tax number must have " + TAX_NUMBER_LENGTH + " digits");
            }
            return taxNumber;
        }
        if (!TAX_NUMBER.matcher(taxNumber).matches()) {
            throw new BusinessException(TAX_NUMBER_INVALID, "Tax number must have at most " + TAX_NUMBER_LENGTH + " letters or digits");
        }
        return taxNumber;
    }

    private static String emailDomain(String email) {
        int separator = email.lastIndexOf('@');
        if (separator < 1 || separator == email.length() - 1) {
            throw new BusinessException(EMAIL_INVALID, "Email is invalid");
        }
        return email.substring(separator + 1);
    }
}
