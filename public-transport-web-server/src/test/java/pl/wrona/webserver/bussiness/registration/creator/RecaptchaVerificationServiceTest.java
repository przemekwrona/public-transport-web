package pl.wrona.webserver.bussiness.registration.creator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import pl.wrona.webserver.exception.BusinessException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

class RecaptchaVerificationServiceTest {

    private static final String VERIFY_URL = "https://www.google.com/recaptcha/api/siteverify";

    private MockRestServiceServer server;
    private RecaptchaVerificationService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(VERIFY_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        service = new RecaptchaVerificationService("test-secret", builder.build());
    }

    @Test
    void acceptsATokenGoogleMarksAsSuccessful() {
        server.expect(requestTo(VERIFY_URL))
                .andExpect(method(POST))
                .andExpect(content().string(allOf(
                        containsString("secret=test-secret"),
                        containsString("response=captcha-token"),
                        containsString("remoteip=203.0.113.10"))))
                .andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

        assertThatCode(() -> service.verify("captcha-token", "203.0.113.10")).doesNotThrowAnyException();
        server.verify();
    }

    @Test
    void omitsTheRemoteAddressWhenItIsBlank() {
        server.expect(requestTo(VERIFY_URL))
                .andExpect(content().string(allOf(
                        containsString("response=captcha-token"),
                        not(containsString("remoteip")))))
                .andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

        service.verify("captcha-token", "  ");
        server.verify();
    }

    @Test
    void rejectsATokenGoogleMarksAsFailed() {
        server.expect(requestTo(VERIFY_URL))
                .andRespond(withSuccess("{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> service.verify("captcha-token", "203.0.113.10"))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RecaptchaVerificationService.CAPTCHA_INVALID);
    }

    @Test
    void rejectsWhenGoogleCannotBeReached() {
        server.expect(requestTo(VERIFY_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> service.verify("captcha-token", "203.0.113.10"))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RecaptchaVerificationService.CAPTCHA_INVALID);
    }

    @Test
    void rejectsABlankTokenWithoutCallingGoogle() {
        assertThatThrownBy(() -> service.verify("  ", "203.0.113.10"))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(RecaptchaVerificationService.CAPTCHA_INVALID);
        server.verify();
    }
}
