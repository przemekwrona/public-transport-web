package pl.wrona.webserver.bussiness.license;

import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.LicenseApi;
import org.igeolab.iot.pt.server.api.model.AgencyLicenseResponse;
import org.igeolab.iot.pt.server.api.model.AssignLicenseRequest;
import org.igeolab.iot.pt.server.api.model.LicensePlansResponse;
import org.igeolab.iot.pt.server.api.model.Status;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.wrona.webserver.bussiness.license.creator.StarterLicenseAssigner;
import pl.wrona.webserver.bussiness.license.details.AgencyLicenseDetailsService;
import pl.wrona.webserver.bussiness.license.plan.LicensePlanQueryService;

@RestController
@AllArgsConstructor
@RequestMapping("${webserver.context.path}")
public class LicenseController implements LicenseApi {

    private final AgencyLicenseDetailsService agencyLicenseDetailsService;
    private final LicensePlanQueryService licensePlanQueryService;
    private final StarterLicenseAssigner starterLicenseAssigner;

    @Override
    public ResponseEntity<AgencyLicenseResponse> getAgencyLicense(String agency) {
        return ResponseEntity.ok(agencyLicenseDetailsService.getAgencyLicense(agency));
    }

    @Override
    public ResponseEntity<Status> assignStarterLicense(String agency, AssignLicenseRequest assignLicenseRequest) {
        return ResponseEntity.ok(starterLicenseAssigner.assign(agency, assignLicenseRequest));
    }

    @Override
    public ResponseEntity<LicensePlansResponse> getActiveLicensePlans() {
        return ResponseEntity.ok(licensePlanQueryService.findActive());
    }
}
