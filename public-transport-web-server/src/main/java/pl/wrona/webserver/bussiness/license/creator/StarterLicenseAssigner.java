package pl.wrona.webserver.bussiness.license.creator;

import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.model.AssignLicenseRequest;
import org.igeolab.iot.pt.server.api.model.LicensePlan;
import org.igeolab.iot.pt.server.api.model.Status;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.core.AgencyRepository;
import pl.wrona.webserver.core.agency.AgencyEntity;
import pl.wrona.webserver.core.license.LicenseEntity;
import pl.wrona.webserver.core.license.LicensePlanEntity;
import pl.wrona.webserver.core.license.LicensePlanName;
import pl.wrona.webserver.core.license.LicensePlanQueryRepository;
import pl.wrona.webserver.core.license.LicenseQueryRepository;
import pl.wrona.webserver.exception.BusinessException;
import pl.wrona.webserver.security.PreAgencyAuthorize;

import java.time.LocalDateTime;

@Service
@AllArgsConstructor
public class StarterLicenseAssigner {

    static final String ALREADY_ASSIGNED = "ERROR:202612111743";
    static final String PLAN_UNAVAILABLE = "ERROR:202612111744";
    static final String PERIOD_INVALID = "ERROR:202612111819";

    private final AgencyRepository agencyRepository;
    private final LicensePlanQueryRepository licensePlanQueryRepository;
    private final LicenseQueryRepository licenseQueryRepository;
    private final DateTimeProvider dateTimeProvider;

    @Transactional
    @PreAgencyAuthorize(roles = {
            PreAgencyAuthorize.Role.SUPER_USER,
            PreAgencyAuthorize.Role.AGENCY_OWNER,
            PreAgencyAuthorize.Role.AGENCY_ADMIN
    })
    public Status assign(String instance, AssignLicenseRequest assignLicenseRequest) {
        LicensePlan plan = assignLicenseRequest.getPlan();
        Integer period = assignLicenseRequest.getPeriod();

        if (period == null || period < 1) {
            throw new BusinessException(PERIOD_INVALID, "License period must be at least one month");
        }
        AgencyEntity agency = agencyRepository.findByAgencyCodeEquals(instance);
        if (agency.getCurrentLicense() != null && LicensePlan.STARTER.equals(plan)) {
            throw new BusinessException(ALREADY_ASSIGNED, "The agency already has a current license");
        }
        LocalDateTime now = dateTimeProvider.now();
        LicensePlanEntity selected = activePlan(plan, now);
        LicenseEntity license = new LicenseEntity();
        license.setLicenseCode(licenseCode(agency, selected.getName()));
        license.setAgency(agency);
        license.setPlan(selected);
        license.setStartAt(now);
        license.setExpiredAt(now.plusMonths(period));
        agency.setCurrentLicense(licenseQueryRepository.save(license));
        agencyRepository.save(agency);

        return new Status().status(Status.StatusEnum.SUCCESS);
    }

    private LicensePlanEntity activePlan(LicensePlan requested, LocalDateTime now) {
        if (requested == null) {
            throw new BusinessException(PLAN_UNAVAILABLE, "License plan is not active");
        }
        LicensePlanName name = LicensePlanName.valueOf(requested.name());
        return licensePlanQueryRepository.findAll().stream()
                .filter(plan -> plan.getName() == name)
                .filter(plan -> active(plan, now))
                .findFirst()
                .orElseThrow(() -> new BusinessException(PLAN_UNAVAILABLE, "License plan is not active"));
    }

    private String licenseCode(AgencyEntity agency, LicensePlanName plan) {
        String base = plan.name() + "-" + agency.getAgencyCode();
        if (base.length() > 32) {
            base = base.substring(0, 32);
        }
        if (licenseQueryRepository.findByLicenseCode(base).isEmpty()) {
            return base;
        }
        for (int suffix = 2; suffix < 100; suffix++) {
            String tail = "-" + suffix;
            String candidate = base.substring(0, Math.min(base.length(), 32 - tail.length())) + tail;
            if (licenseQueryRepository.findByLicenseCode(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new BusinessException(PLAN_UNAVAILABLE, "License plan is not active");
    }

    private static boolean active(LicensePlanEntity plan, LocalDateTime now) {
        return plan.isEnabled()
                && plan.getStartAt() != null
                && plan.getExpiredAt() != null
                && !plan.getStartAt().isAfter(now)
                && plan.getExpiredAt().isAfter(now);
    }
}
