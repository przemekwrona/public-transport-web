package pl.wrona.webserver.bussiness.license.details;

import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.model.AgencyLicense;
import org.igeolab.iot.pt.server.api.model.AgencyLicenseResponse;
import org.igeolab.iot.pt.server.api.model.LicensePlan;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.core.AgencyRepository;
import pl.wrona.webserver.core.agency.AgencyEntity;
import pl.wrona.webserver.core.license.LicenseEntity;
import pl.wrona.webserver.core.license.LicensePlanEntity;
import pl.wrona.webserver.core.license.LicenseQueryRepository;
import pl.wrona.webserver.security.PreAgencyAuthorize;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class AgencyLicenseDetailsService {

    private final AgencyRepository agencyRepository;
    private final LicenseQueryRepository licenseQueryRepository;

    @Transactional(readOnly = true)
    @PreAgencyAuthorize(roles = {
            PreAgencyAuthorize.Role.SUPER_USER,
            PreAgencyAuthorize.Role.AGENCY_OWNER,
            PreAgencyAuthorize.Role.AGENCY_ADMIN,
            PreAgencyAuthorize.Role.PLANNER,
            PreAgencyAuthorize.Role.BRIGADIER,
            PreAgencyAuthorize.Role.DISPATCHER,
            PreAgencyAuthorize.Role.DRIVER
    })
    public AgencyLicenseResponse getAgencyLicense(String instance) {
        AgencyEntity agencyEntity = agencyRepository.findByAgencyCodeEquals(instance);
        return new AgencyLicenseResponse()
                .license(select(licenseQueryRepository.findByAgency(agencyEntity), LocalDateTime.now())
                        .map(this::toLicense)
                        .orElse(null));
    }

    static Optional<LicenseEntity> select(List<LicenseEntity> licenses, LocalDateTime now) {
        return licenses.stream().max(Comparator
                .comparing((LicenseEntity license) -> current(license, now))
                .thenComparing(LicenseEntity::getStartAt, Comparator.nullsFirst(Comparator.naturalOrder())));
    }

    private static boolean current(LicenseEntity license, LocalDateTime now) {
        boolean started = license.getStartAt() == null || !license.getStartAt().isAfter(now);
        boolean open = license.getExpiredAt() == null || license.getExpiredAt().isAfter(now);
        return started && open;
    }

    private AgencyLicense toLicense(LicenseEntity entity) {
        AgencyLicense license = new AgencyLicense()
                .licenseCode(entity.getLicenseCode())
                .startAt(entity.getStartAt())
                .expiredAt(entity.getExpiredAt());
        LicensePlanEntity plan = entity.getPlan();
        if (plan == null) {
            return license;
        }
        return license
                .planName(plan.getLicenseName())
                .plan(plan.getName() == null ? null : LicensePlan.fromValue(plan.getName().name()))
                .maxRoutes(plan.getMaxRoutes())
                .maxTrips(plan.getMaxTrips())
                .maxCalendars(plan.getMaxCalendars())
                .maxBrigades(plan.getMaxBrigades())
                .priceMonthly(plan.getPriceMonthly() == null ? null : plan.getPriceMonthly().doubleValue())
                .priceYearly(plan.getPriceYearly() == null ? null : plan.getPriceYearly().doubleValue())
                .discount(plan.getDiscount())
                .currencyCode(plan.getCurrencyCode());
    }
}
