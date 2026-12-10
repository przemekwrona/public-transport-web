package pl.wrona.webserver.bussiness.registration.creator;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.igeolab.iot.pt.server.api.model.RegisterAccountClaimRequest;
import org.igeolab.iot.pt.server.api.model.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pl.wrona.webserver.bussiness.registration.RegisterAccountClaimController;
import pl.wrona.webserver.bussiness.registration.password.RegisterAccountActivationService;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RegisterAccountClaimController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class RegisterAccountClaimRequestValidationTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RegisterAccountClaimCreatorService registerAccountClaimCreatorService;

    @MockBean
    private RegisterAccountActivationService registerAccountActivationService;

    @Test
    void acceptsARequestWhoseFieldsStayInsideTheSwaggerSchema() throws Exception {
        when(registerAccountClaimCreatorService.register(any(), any()))
                .thenReturn(new Status().status(Status.StatusEnum.CREATED));
        Map<String, Object> body = body();
        body.put("entityName", "a".repeat(255));
        body.put("countryCode", "pol");
        body.put("taxNumber", "AB12345678");
        body.put("phoneDialCode", "+999");
        body.put("phone", "1".repeat(15));
        body.put("busLineCount", 9999);
        body.put("website", "w".repeat(255));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"));

        RegisterAccountClaimRequest request = capturedRequest();
        assertThat(request.getEntityName()).isEqualTo("a".repeat(255));
        assertThat(request.getCountryCode()).isEqualTo("pol");
        assertThat(request.getTaxNumber()).isEqualTo("AB12345678");
        assertThat(request.getEmail()).isEqualTo("biuro@gmina.pl");
        assertThat(request.getPhoneDialCode()).isEqualTo("+999");
        assertThat(request.getPhone()).isEqualTo("1".repeat(15));
        assertThat(request.getBusLineCount()).isEqualTo(9999);
        assertThat(request.getWebsite()).isEqualTo("w".repeat(255));
        assertThat(request.getCaptchaToken()).isEqualTo("captcha-token");
    }

    @Test
    void acceptsTheLowerBoundsFromTheSwaggerSchema() throws Exception {
        when(registerAccountClaimCreatorService.register(any(), any()))
                .thenReturn(new Status().status(Status.StatusEnum.CREATED));
        Map<String, Object> body = body();
        body.put("countryCode", "de");
        body.put("taxNumber", "A");
        body.put("phoneDialCode", "+1");
        body.put("phone", "123456");
        body.put("busLineCount", 0);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(body)))
                .andExpect(status().isCreated());

        RegisterAccountClaimRequest request = capturedRequest();
        assertThat(request.getCountryCode()).isEqualTo("de");
        assertThat(request.getTaxNumber()).isEqualTo("A");
        assertThat(request.getPhoneDialCode()).isEqualTo("+1");
        assertThat(request.getPhone()).isEqualTo("123456");
        assertThat(request.getBusLineCount()).isZero();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fieldsOutsideTheSwaggerSchema")
    void rejectsAFieldOutsideTheSwaggerSchema(String field, Map<String, Object> body) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(body)))
                .andExpect(status().isBadRequest());

        verify(registerAccountClaimCreatorService, never()).register(any(), any());
    }

    static Stream<Arguments> fieldsOutsideTheSwaggerSchema() {
        return Stream.of(
                invalid("entityName is required", body("entityName", null)),
                invalid("entityName is empty", body("entityName", "")),
                invalid("entityName is blank", body("entityName", "   ")),
                invalid("entityName has surrounding spaces", body("entityName", " Gmina ")),
                invalid("entityName is longer than 255 characters", body("entityName", "a".repeat(256))),
                invalid("countryCode is required", body("countryCode", null)),
                invalid("countryCode is shorter than 2 letters", body("countryCode", "p")),
                invalid("countryCode is longer than 3 letters", body("countryCode", "pols")),
                invalid("countryCode must be lowercase letters", body("countryCode", "PL")),
                invalid("countryCode must match the letter pattern", body("countryCode", "p1")),
                invalid("taxNumber is required", body("taxNumber", null)),
                invalid("taxNumber is longer than 10 characters", body("taxNumber", "1".repeat(11))),
                invalid("email is required", body("email", null)),
                invalid("email is empty", body("email", "")),
                invalid("email is blank", body("email", "   ")),
                invalid("email has surrounding spaces", body("email", " biuro@gmina.pl ")),
                invalid("email must be an email", body("email", "biuro.gmina.pl")),
                invalid("email is longer than 254 characters", body("email", "a".repeat(246) + "@gmina.pl")),
                invalid("phoneDialCode is required", body("phoneDialCode", null)),
                invalid("phoneDialCode is shorter than 2 characters", body("phoneDialCode", "1")),
                invalid("phoneDialCode must start with a plus", body("phoneDialCode", "48")),
                invalid("phoneDialCode must be a calling code", body("phoneDialCode", "0048")),
                invalid("phoneDialCode is longer than 4 characters", body("phoneDialCode", "+1234")),
                invalid("phone is required", body("phone", null)),
                invalid("phone is shorter than 6 digits", body("phone", "12345")),
                invalid("phone is longer than 15 digits", body("phone", "1".repeat(16))),
                invalid("phone must be digits", body("phone", "123456a")),
                invalid("busLineCount is required", body("busLineCount", null)),
                invalid("busLineCount is below 0", body("busLineCount", -1)),
                invalid("busLineCount is above 9999", body("busLineCount", 10000)),
                invalid("website is longer than 255 characters", body("website", "w".repeat(256))),
                invalid("captchaToken is required", body("captchaToken", null)),
                invalid("captchaToken is empty", body("captchaToken", "")),
                invalid("captchaToken is blank", body("captchaToken", "   ")),
                invalid("captchaToken contains a space", body("captchaToken", "captcha token")),
                invalid("captchaToken is longer than 4096 characters", body("captchaToken", "a".repeat(4097))));
    }

    private RegisterAccountClaimRequest capturedRequest() {
        var captor = org.mockito.ArgumentCaptor.forClass(RegisterAccountClaimRequest.class);
        verify(registerAccountClaimCreatorService).register(captor.capture(), any());
        return captor.getValue();
    }

    private static Arguments invalid(String name, Map<String, Object> body) {
        return Arguments.of(name, body);
    }

    private static Map<String, Object> body(String field, Object value) {
        Map<String, Object> body = body();
        body.put(field, value);
        return body;
    }

    private static Map<String, Object> body() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("entityName", "Gmina Przykład");
        body.put("countryCode", "pl");
        body.put("taxNumber", "1234567890");
        body.put("email", "biuro@gmina.pl");
        body.put("phoneDialCode", "+48");
        body.put("phone", "123456789");
        body.put("busLineCount", 12);
        body.put("captchaToken", "captcha-token");
        return body;
    }
}
