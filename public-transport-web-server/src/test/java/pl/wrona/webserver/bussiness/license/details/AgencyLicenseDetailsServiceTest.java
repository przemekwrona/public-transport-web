package pl.wrona.webserver.bussiness.license.details;

import org.igeolab.iot.pt.server.api.model.AgencyLicenseResponse;
import org.igeolab.iot.pt.server.api.model.LicensePlan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.wrona.webserver.core.AgencyRepository;
import pl.wrona.webserver.core.agency.AgencyEntity;
import pl.wrona.webserver.core.license.LicenseEntity;
import pl.wrona.webserver.core.license.LicensePlanEntity;
import pl.wrona.webserver.core.license.LicensePlanName;
import pl.wrona.webserver.core.license.LicenseQueryRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgencyLicenseDetailsServiceTest {

    @Mock
    private AgencyRepository agencyRepository;
    @Mock
    private LicenseQueryRepository licenseQueryRepository;

    @InjectMocks
    private AgencyLicenseDetailsService agencyLicenseDetailsService;

    @Test
    void returnsNoLicenseWhenTheAgencyHasNone() {
        AgencyEntity agency = new AgencyEntity();
        when(agencyRepository.findByAgencyCodeEquals("NEXTSTOP")).thenReturn(agency);
        when(licenseQueryRepository.findByAgency(agency)).thenReturn(List.of());

        AgencyLicenseResponse response = agencyLicenseDetailsService.getAgencyLicense("NEXTSTOP");

        assertThat(response.getLicense()).isNull();
    }

    @Test
    void returnsTheCurrentLicenseAheadOfAnExpiredOne() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 11, 12, 0);
        LicenseEntity expired = license("OLD", LocalDateTime.of(2020, 1, 1, 0, 0), LocalDateTime.of(2021, 1, 1, 0, 0));
        LicenseEntity current = license("CURRENT", LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));
        current.setPlan(plan());

        assertThat(AgencyLicenseDetailsService.select(List.of(expired, current), now)).contains(current);
    }

    @Test
    void mapsTheAssignedPlan() {
        AgencyEntity agency = new AgencyEntity();
        LicenseEntity current = license("LIC-1", LocalDateTime.of(2020, 1, 1, 0, 0), LocalDateTime.of(2099, 1, 1, 0, 0));
        current.setPlan(plan());
        when(agencyRepository.findByAgencyCodeEquals("NEXTSTOP")).thenReturn(agency);
        when(licenseQueryRepository.findByAgency(agency)).thenReturn(List.of(current));

        AgencyLicenseResponse response = agencyLicenseDetailsService.getAgencyLicense("NEXTSTOP");

        assertThat(response.getLicense().getLicenseCode()).isEqualTo("LIC-1");
        assertThat(response.getLicense().getPlanName()).isEqualTo("Starter Plan");
        assertThat(response.getLicense().getPlan()).isEqualTo(LicensePlan.STARTER);
        assertThat(response.getLicense().getMaxRoutes()).isEqualTo(5);
        assertThat(response.getLicense().getMaxTrips()).isEqualTo(4);
        assertThat(response.getLicense().getMaxCalendars()).isEqualTo(3);
        assertThat(response.getLicense().getMaxBrigades()).isEqualTo(5);
        assertThat(response.getLicense().getPriceMonthly()).isEqualTo(0.0);
        assertThat(response.getLicense().getPriceYearly()).isEqualTo(0.0);
        assertThat(response.getLicense().getDiscount()).isEqualTo(0);
        assertThat(response.getLicense().getCurrencyCode()).isEqualTo("PLN");
    }

    private static LicenseEntity license(String code, LocalDateTime startAt, LocalDateTime expiredAt) {
        LicenseEntity license = new LicenseEntity();
        license.setLicenseCode(code);
        license.setStartAt(startAt);
        license.setExpiredAt(expiredAt);
        return license;
    }

    private static LicensePlanEntity plan() {
        LicensePlanEntity plan = new LicensePlanEntity();
        plan.setLicenseName("Starter Plan");
        plan.setName(LicensePlanName.STARTER);
        plan.setMaxRoutes(5);
        plan.setMaxTrips(4);
        plan.setMaxCalendars(3);
        plan.setMaxBrigades(5);
        plan.setPriceMonthly(new BigDecimal("0.00"));
        plan.setPriceYearly(new BigDecimal("0.00"));
        plan.setDiscount(0);
        plan.setCurrencyCode("PLN");
        return plan;
    }
}
