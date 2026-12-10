package pl.wrona.webserver.bussiness.registration.creator;

import org.igeolab.iot.pt.server.api.model.RegisterAccountClaimRequest;
import org.igeolab.iot.pt.server.api.model.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.exception.BusinessException;
import pl.wrona.webserver.security.AppUserRepository;
import pl.wrona.webserver.security.RegisterAccountClaimEntity;
import pl.wrona.webserver.security.RegisterAccountClaimRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegisterAccountClaimCreatorServiceTest {

    private static final String TOKEN = "signed-token";
    private static final long CLAIM_ID = 7L;
    private static final String IP_ADDRESS = "203.0.113.10";
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 11, 22, 15, 0);
    private static final Instant EXPIRES_AT = CREATED_AT.plus(ConfirmationTokenGenerator.TTL).toInstant(ZoneOffset.UTC);

    private final AppUserRepository appUserRepository = mock(AppUserRepository.class);
    private final RegisterAccountClaimRepository claimRepository = mock(RegisterAccountClaimRepository.class);
    private final ConfirmationTokenGenerator tokenGenerator = mock(ConfirmationTokenGenerator.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final DateTimeProvider dateTimeProvider = mock(DateTimeProvider.class);
    private final RecaptchaVerificationService recaptcha = mock(RecaptchaVerificationService.class);
    private final RegisterAccountClaimCreatorService service = new RegisterAccountClaimCreatorService(
            appUserRepository, claimRepository, tokenGenerator, events, dateTimeProvider, recaptcha);

    @BeforeEach
    void clock() {
        when(dateTimeProvider.now()).thenReturn(CREATED_AT);
        when(dateTimeProvider.toInstant(CREATED_AT.plus(ConfirmationTokenGenerator.TTL))).thenReturn(EXPIRES_AT);
    }

    @Test
    void storesTheClaimAndAsksForConfirmation() {
        when(tokenGenerator.encode(CLAIM_ID, EXPIRES_AT)).thenReturn(TOKEN);
        when(claimRepository.save(any(RegisterAccountClaimEntity.class))).thenAnswer(invocation -> {
            RegisterAccountClaimEntity claim = invocation.getArgument(0);
            claim.setId(CLAIM_ID);
            return claim;
        });

        Status status = service.register(request(), IP_ADDRESS);

        assertThat(status.getStatus()).isEqualTo(Status.StatusEnum.CREATED);
        verify(claimRepository).save(org.mockito.ArgumentMatchers.argThat(claim ->
                claim.getEntityName().equals("Gmina Przykład")
                        && claim.getCountryCode().equals("pl")
                        && claim.getTaxNumber().equals("1234567890")
                        && claim.getEmail().equals("biuro@gmina.pl")
                        && claim.getEmailDomain().equals("gmina.pl")
                        && claim.getPhoneDialCode().equals("+48")
                        && claim.getPhone().equals("123456789")
                        && claim.getBusLineCount().equals(12)
                        && claim.getCreatedAt().equals(CREATED_AT)
                        && claim.getIpAddress().equals(IP_ADDRESS)));
        verify(events).publishEvent(new RegisterAccountConfirmationRequestedEvent(
                "biuro@gmina.pl", "Gmina Przykład", TOKEN, CREATED_AT.plus(ConfirmationTokenGenerator.TTL)));
        verify(recaptcha).verify("captcha-token", IP_ADDRESS);
    }

    @Test
    void rejectsAnInvalidCaptchaBeforeSavingTheClaim() {
        doThrow(new BusinessException(RecaptchaVerificationService.CAPTCHA_INVALID, "Captcha was rejected"))
                .when(recaptcha).verify("captcha-token", IP_ADDRESS);

        assertThatThrownBy(() -> service.register(request(), IP_ADDRESS))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RecaptchaVerificationService.CAPTCHA_INVALID);
        verify(claimRepository, never()).save(any());
        verify(events, never()).publishEvent(any());
    }

    @Test
    void acceptsTheClaimWithoutSavingWhenTheWebsiteFieldIsFilled() {
        Status status = service.register(request().website("https://spam.example"), IP_ADDRESS);

        assertThat(status.getStatus()).isEqualTo(Status.StatusEnum.CREATED);
        verify(claimRepository, never()).save(any());
        verify(events, never()).publishEvent(any());
    }

    @Test
    void rejectsAnEmailThatAlreadyHasAnAccount() {
        when(appUserRepository.existsByEmailIgnoreCase("biuro@gmina.pl")).thenReturn(true);

        assertThatThrownBy(() -> service.register(request(), IP_ADDRESS))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RegisterAccountClaimCreatorService.EMAIL_TAKEN);
        verify(claimRepository, never()).save(any());
    }

    @Test
    void rejectsAPendingClaimForTheSameEmail() {
        when(claimRepository.existsByEmailIgnoreCaseAndAgencyRegisteredFalseAndCreatedAtAfter("biuro@gmina.pl", CREATED_AT.minus(ConfirmationTokenGenerator.TTL))).thenReturn(true);

        assertThatThrownBy(() -> service.register(request(), IP_ADDRESS))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RegisterAccountClaimCreatorService.EMAIL_PENDING);
    }

    @Test
    void rejectsATaxNumberThatIsNotTenDigits() {
        RegisterAccountClaimRequest claim = request().taxNumber("123456789");

        assertThatThrownBy(() -> service.register(claim, IP_ADDRESS))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RegisterAccountClaimCreatorService.TAX_NUMBER_INVALID);
    }

    @Test
    void rejectsLettersInAPolishTaxNumber() {
        RegisterAccountClaimRequest claim = request().taxNumber("PL12345678");

        assertThatThrownBy(() -> service.register(claim, IP_ADDRESS))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RegisterAccountClaimCreatorService.TAX_NUMBER_INVALID);
    }

    @Test
    void acceptsLettersInAForeignTaxNumber() {
        when(tokenGenerator.encode(CLAIM_ID, EXPIRES_AT)).thenReturn(TOKEN);
        when(claimRepository.save(any(RegisterAccountClaimEntity.class))).thenAnswer(invocation -> {
            RegisterAccountClaimEntity claim = invocation.getArgument(0);
            claim.setId(CLAIM_ID);
            return claim;
        });

        service.register(request().countryCode("de").taxNumber("DE12345678"), IP_ADDRESS);

        verify(claimRepository).save(org.mockito.ArgumentMatchers.argThat(claim ->
                claim.getCountryCode().equals("de") && claim.getTaxNumber().equals("DE12345678")));
    }

    private static RegisterAccountClaimRequest request() {
        return new RegisterAccountClaimRequest()
                .entityName("Gmina Przykład")
                .taxNumber("123 456 78 90")
                .email("biuro@gmina.pl")
                .phoneDialCode("+48")
                .phone("123456789")
                .busLineCount(12)
                .captchaToken("captcha-token");
    }
}
