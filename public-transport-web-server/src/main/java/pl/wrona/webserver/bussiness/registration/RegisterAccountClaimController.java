package pl.wrona.webserver.bussiness.registration;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.RegistrationApi;
import org.igeolab.iot.pt.server.api.model.RegisterAccountClaimRequest;
import org.igeolab.iot.pt.server.api.model.RegisterAccountConfirmationRequest;
import org.igeolab.iot.pt.server.api.model.RegisterAccountConfirmationResponse;
import org.igeolab.iot.pt.server.api.model.RegisterAccountPasswordRequest;
import org.igeolab.iot.pt.server.api.model.Status;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pl.wrona.webserver.bussiness.registration.creator.RegisterAccountClaimCreatorService;
import pl.wrona.webserver.bussiness.registration.password.RegisterAccountActivationService;

import static org.springframework.http.HttpStatus.CREATED;

@RestController
@AllArgsConstructor
@RequestMapping("${webserver.context.path}")
public class RegisterAccountClaimController implements RegistrationApi {

    private final RegisterAccountClaimCreatorService registerAccountClaimCreatorService;
    private final RegisterAccountActivationService registerAccountActivationService;

    @Override
    public ResponseEntity<Status> registerAccount(RegisterAccountClaimRequest registerAccountClaimRequest) {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        return ResponseEntity.status(CREATED).body(
                registerAccountClaimCreatorService.register(registerAccountClaimRequest, HttpServletRequestUtils.clientIp(request)));
    }

    @Override
    public ResponseEntity<RegisterAccountConfirmationResponse> confirmRegisterAccount(RegisterAccountConfirmationRequest request) {
        return ResponseEntity.ok(new RegisterAccountConfirmationResponse()
                .token(registerAccountActivationService.confirm(request.getToken())));
    }

    @Override
    public ResponseEntity<Status> setRegisterAccountPassword(RegisterAccountPasswordRequest request) {
        return ResponseEntity.status(CREATED).body(registerAccountActivationService.setPassword(
                request.getToken(),
                request.getPassword(),
                request.getRepeatedPassword()));
    }

}
