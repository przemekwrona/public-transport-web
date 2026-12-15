package pl.wrona.webserver.bussiness.license.creator;

import org.igeolab.iot.pt.server.api.model.AssignLicenseRequest;
import org.igeolab.iot.pt.server.api.model.LicensePlan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.core.AgencyRepository;
import pl.wrona.webserver.core.agency.AgencyEntity;
import pl.wrona.webserver.core.license.LicenseEntity;
import pl.wrona.webserver.core.license.LicensePlanEntity;
import pl.wrona.webserver.core.license.LicensePlanName;
import pl.wrona.webserver.core.license.LicensePlanQueryRepository;
import pl.wrona.webserver.core.license.LicenseQueryRepository;
import pl.wrona.webserver.exception.BusinessException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StarterLicenseAssignerTest {

    @Mock
    private AgencyRepository agencyRepository;
    @Mock
    private LicensePlanQueryRepository licensePlanQueryRepository;
    @Mock
    private LicenseQueryRepository licenseQueryRepository;
    @Mock
    private DateTimeProvider dateTimeProvider;

    @InjectMocks
    private StarterLicenseAssigner starterLicenseAssigner;

    @Test
    void assignsTheStarterPlanWhenTheAgencyHasNoCurrentLicense() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 11, 17, 0);
        AgencyEntity agency = new AgencyEntity();
        agency.setAgencyCode("NEXTSTOP");
        LicensePlanEntity plan = plan();
        LicenseEntity saved = new LicenseEntity();

        var request = new AssignLicenseRequest()
                .plan(LicensePlan.STARTER)
                .period(6);

        when(agencyRepository.findByAgencyCodeEquals("NEXTSTOP")).thenReturn(agency);
        when(dateTimeProvider.now()).thenReturn(now);
        when(licensePlanQueryRepository.findAll()).thenReturn(List.of(plan));
        when(licenseQueryRepository.findByLicenseCode("STARTER-NEXTSTOP")).thenReturn(Optional.empty());
        when(licenseQueryRepository.save(any(LicenseEntity.class))).thenReturn(saved);

        starterLicenseAssigner.assign("NEXTSTOP", request);

        ArgumentCaptor<LicenseEntity> license = ArgumentCaptor.forClass(LicenseEntity.class);
        verify(licenseQueryRepository).save(license.capture());
        assertThat(license.getValue().getLicenseCode()).isEqualTo("STARTER-NEXTSTOP");
        assertThat(license.getValue().getAgency()).isSameAs(agency);
        assertThat(license.getValue().getPlan()).isSameAs(plan);
        assertThat(license.getValue().getStartAt()).isEqualTo(now);
        assertThat(license.getValue().getExpiredAt()).isEqualTo(now.plusMonths(6));
        assertThat(agency.getCurrentLicense()).isSameAs(saved);
        verify(agencyRepository).save(agency);
    }

    @Test
    void rejectsAssignmentWhenTheAgencyAlreadyHasACurrentLicense() {
        AgencyEntity agency = new AgencyEntity();
        agency.setCurrentLicense(new LicenseEntity());
        when(agencyRepository.findByAgencyCodeEquals("NEXTSTOP")).thenReturn(agency);

        var request = new AssignLicenseRequest()
                .plan(LicensePlan.STARTER)
                .period(6);

        assertThatThrownBy(() -> starterLicenseAssigner.assign("NEXTSTOP", request))
                .isInstanceOf(BusinessException.class)
                .extracting("exceptionCode")
                .isEqualTo(StarterLicenseAssigner.ALREADY_ASSIGNED);
        verify(licenseQueryRepository, never()).save(any());
    }

    private static LicensePlanEntity plan() {
        LicensePlanEntity plan = new LicensePlanEntity();
        plan.setName(LicensePlanName.STARTER);
        plan.setPeriodInMonths(1);
        plan.setStartAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        plan.setExpiredAt(LocalDateTime.of(2099, 12, 31, 23, 59));
        plan.setEnabled(true);
        return plan;
    }
}
