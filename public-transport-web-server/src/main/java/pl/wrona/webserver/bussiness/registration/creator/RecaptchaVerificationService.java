package pl.wrona.webserver.bussiness.registration.creator;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pl.wrona.webserver.exception.BusinessException;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
public class RecaptchaVerificationService {

    static final String CAPTCHA_INVALID = "ERROR:202612092333";

    @Value("${recaptcha.secret}")
    private final String secret;

    @Value("${recaptcha.verify-url}")
    private final RestClient restClient;

    @Autowired
    public RecaptchaVerificationService(
            @Value("${recaptcha.secret}") String secret,
            @Value("${recaptcha.verify-url}") String verifyUrl) {
        this(secret, client(verifyUrl));
    }

    RecaptchaVerificationService(String secret, RestClient restClient) {
        this.secret = secret;
        this.restClient = restClient;
    }

    public void verify(String token, String ipAddress) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(CAPTCHA_INVALID, "Captcha is required");
        }
        RecaptchaSiteverifyResponse response;
        try {
            response = restClient.post()
                    .uri("")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form(token, ipAddress))
                    .retrieve()
                    .body(RecaptchaSiteverifyResponse.class);
        } catch (RestClientException exception) {
            log.warn("reCAPTCHA verification could not be completed");
            throw new BusinessException(CAPTCHA_INVALID, "Captcha could not be verified");
        }
        if (response == null || !response.isSuccess()) {
            log.warn("reCAPTCHA rejected a registration token: {}", response == null ? List.of() : response.getErrorCodes());
            throw new BusinessException(CAPTCHA_INVALID, "Captcha was rejected");
        }
    }

    private MultiValueMap<String, String> form(String token, String ipAddress) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secret);
        form.add("response", token);
        if (ipAddress != null && !ipAddress.isBlank()) {
            form.add("remoteip", ipAddress);
        }
        return form;
    }

    private static RestClient client(String verifyUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder()
                .baseUrl(verifyUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    static class RecaptchaSiteverifyResponse {
        private boolean success;
        @JsonProperty("error-codes")
        private List<String> errorCodes = List.of();
    }
}
