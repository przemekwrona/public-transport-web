package pl.wrona.webserver.bussiness.license.creator;

import lombok.AllArgsConstructor;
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
    static final String STARTER_UNAVAILABLE = "ERROR:202612111744";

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
    public void assign(String instance) {
        AgencyEntity agency = agencyRepository.findByAgencyCodeEquals(instance);
        if (agency.getCurrentLicense() != null) {
            throw new BusinessException(ALREADY_ASSIGNED, "The agency already has a current license");
        }
        LocalDateTime now = dateTimeProvider.now();
        LicensePlanEntity plan = starter(now);
        LicenseEntity license = new LicenseEntity();
        license.setLicenseCode(licenseCode(agency));
        license.setAgency(agency);
        license.setPlan(plan);
        license.setStartAt(now);
        license.setExpiredAt(now.plusMonths(plan.getPeriodInMonths()));
        agency.setCurrentLicense(licenseQueryRepository.save(license));
        agencyRepository.save(agency);
    }

    private LicensePlanEntity starter(LocalDateTime now) {
        return licensePlanQueryRepository.findAll().stream()
                .filter(plan -> plan.getName() == LicensePlanName.STARTER)
                .filter(plan -> active(plan, now))
                .findFirst()
                .orElseThrow(() -> new BusinessException(STARTER_UNAVAILABLE, "Starter plan is not active"));
    }

    private String licenseCode(AgencyEntity agency) {
        String base = "STARTER-" + agency.getAgencyCode();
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
        throw new BusinessException(STARTER_UNAVAILABLE, "Starter plan is not active");
    }

    private static boolean active(LicensePlanEntity plan, LocalDateTime now) {
        return plan.getStartAt() != null
                && plan.getExpiredAt() != null
                && !plan.getStartAt().isAfter(now)
                && plan.getExpiredAt().isAfter(now);
    }
}
