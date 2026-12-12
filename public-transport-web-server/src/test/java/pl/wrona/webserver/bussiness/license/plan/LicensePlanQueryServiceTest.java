package pl.wrona.webserver.bussiness.license.plan;

import org.igeolab.iot.pt.server.api.model.LicensePlan;
import org.igeolab.iot.pt.server.api.model.LicensePlanDetails;
import org.igeolab.iot.pt.server.api.model.LicensePlansResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.core.license.LicensePlanEntity;
import pl.wrona.webserver.core.license.LicensePlanName;
import pl.wrona.webserver.core.license.LicensePlanQueryRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LicensePlanQueryServiceTest {

    @Mock
    private LicensePlanQueryRepository licensePlanQueryRepository;
    @Mock
    private DateTimeProvider dateTimeProvider;

    @InjectMocks
    private LicensePlanQueryService licensePlanQueryService;

    @Test
    void returnsPlansWhoseWindowContainsTheCurrentTime() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 11, 12, 0);
        LicensePlanEntity active = plan(2L, LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));
        LicensePlanEntity notStarted = plan(3L, LocalDateTime.of(2027, 1, 1, 0, 0), LocalDateTime.of(2028, 1, 1, 0, 0));
        LicensePlanEntity expired = plan(1L, LocalDateTime.of(2020, 1, 1, 0, 0), LocalDateTime.of(2021, 1, 1, 0, 0));
        when(dateTimeProvider.now()).thenReturn(now);
        when(licensePlanQueryRepository.findAll()).thenReturn(List.of(notStarted, expired, active));

        LicensePlansResponse response = licensePlanQueryService.findActive();

        assertThat(response.getPlans()).extracting(LicensePlanDetails::getLicensePlanId).containsExactly(2L);
    }

    @Test
    void treatsTheStartInstantAsActiveAndTheExpiryInstantAsInactive() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime expired = LocalDateTime.of(2027, 1, 1, 0, 0);
        LicensePlanEntity plan = plan(1L, start, expired);

        assertThat(LicensePlanQueryService.active(plan, start)).isTrue();
        assertThat(LicensePlanQueryService.active(plan, start.minusSeconds(1))).isFalse();
        assertThat(LicensePlanQueryService.active(plan, expired.minusSeconds(1))).isTrue();
        assertThat(LicensePlanQueryService.active(plan, expired)).isFalse();
    }

    @Test
    void skipsAPlanThatIsDisabled() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 11, 12, 0);
        LicensePlanEntity disabled = plan(4L, LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));
        disabled.setEnabled(false);
        when(dateTimeProvider.now()).thenReturn(now);
        when(licensePlanQueryRepository.findAll()).thenReturn(List.of(disabled));

        LicensePlansResponse response = licensePlanQueryService.findActive();

        assertThat(response.getPlans()).isEmpty();
    }

    @Test
    void mapsTheActivePlan() {
        LocalDateTime now = LocalDateTime.of(2026, 6, 1, 8, 0);
        LicensePlanEntity active = plan(7L, LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2099, 12, 31, 23, 59, 59));
        when(dateTimeProvider.now()).thenReturn(now);
        when(licensePlanQueryRepository.findAll()).thenReturn(List.of(active));

        LicensePlanDetails details = licensePlanQueryService.findActive().getPlans().get(0);

        assertThat(details.getLicensePlanId()).isEqualTo(7L);
        assertThat(details.getLicenseName()).isEqualTo("Starter Plan");
        assertThat(details.getPlan()).isEqualTo(LicensePlan.STARTER);
        assertThat(details.getStartAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThat(details.getExpiredAt()).isEqualTo(LocalDateTime.of(2099, 12, 31, 23, 59, 59));
        assertThat(details.getPeriodInMonths()).isEqualTo(1);
        assertThat(details.getMaxRoutes()).isEqualTo(5);
        assertThat(details.getMaxTrips()).isEqualTo(4);
        assertThat(details.getMaxCalendars()).isEqualTo(3);
        assertThat(details.getMaxBrigades()).isEqualTo(5);
        assertThat(details.getPriceMonthly()).isEqualTo(0.0);
        assertThat(details.getPriceYearly()).isEqualTo(0.0);
        assertThat(details.getDiscount()).isEqualTo(0);
        assertThat(details.getEnabled()).isTrue();
        assertThat(details.getCurrencyCode()).isEqualTo("PLN");
    }

    private static LicensePlanEntity plan(Long id, LocalDateTime startAt, LocalDateTime expiredAt) {
        LicensePlanEntity plan = new LicensePlanEntity();
        plan.setLicensePlanId(id);
        plan.setLicenseName("Starter Plan");
        plan.setName(LicensePlanName.STARTER);
        plan.setStartAt(startAt);
        plan.setExpiredAt(expiredAt);
        plan.setPeriodInMonths(1);
        plan.setMaxRoutes(5);
        plan.setMaxTrips(4);
        plan.setMaxCalendars(3);
        plan.setMaxBrigades(5);
        plan.setPriceMonthly(BigDecimal.ZERO);
        plan.setPriceYearly(BigDecimal.ZERO);
        plan.setDiscount(0);
        plan.setEnabled(true);
        plan.setCurrencyCode("PLN");
        return plan;
    }
}
