package pl.wrona.webserver.bussiness.license.plan;

import lombok.AllArgsConstructor;
import org.igeolab.iot.pt.server.api.model.LicensePlan;
import org.igeolab.iot.pt.server.api.model.LicensePlanDetails;
import org.igeolab.iot.pt.server.api.model.LicensePlansResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.wrona.webserver.config.DateTimeProvider;
import pl.wrona.webserver.core.license.LicensePlanEntity;
import pl.wrona.webserver.core.license.LicensePlanQueryRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@AllArgsConstructor
public class LicensePlanQueryService {

    private final LicensePlanQueryRepository licensePlanQueryRepository;
    private final DateTimeProvider dateTimeProvider;

    @Transactional(readOnly = true)
    public LicensePlansResponse findActive() {
        var now = dateTimeProvider.now();

        List<LicensePlanDetails> plans = licensePlanQueryRepository.findAll().stream()
                .filter(plan -> active(plan, now))
                .sorted(Comparator.comparing(LicensePlanEntity::getLicensePlanId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(LicensePlanQueryService::toDetails)
                .toList();

        return new LicensePlansResponse().plans(plans);

    }

    static boolean active(LicensePlanEntity plan, LocalDateTime now) {
        return plan.isEnabled()
                && plan.getStartAt() != null
                && plan.getExpiredAt() != null
                && !plan.getStartAt().isAfter(now)
                && plan.getExpiredAt().isAfter(now);
    }

    private static LicensePlanDetails toDetails(LicensePlanEntity entity) {
        return new LicensePlanDetails()
                .licensePlanId(entity.getLicensePlanId())
                .licenseName(entity.getLicenseName())
                .plan(entity.getName() == null ? null : LicensePlan.fromValue(entity.getName().name()))
                .startAt(entity.getStartAt())
                .expiredAt(entity.getExpiredAt())
                .periodInMonths(entity.getPeriodInMonths())
                .maxRoutes(entity.getMaxRoutes())
                .maxTrips(entity.getMaxTrips())
                .maxCalendars(entity.getMaxCalendars())
                .maxBrigades(entity.getMaxBrigades())
                .priceMonthly(entity.getPriceMonthly() == null ? null : entity.getPriceMonthly().doubleValue())
                .priceYearly(entity.getPriceYearly() == null ? null : entity.getPriceYearly().doubleValue())
                .discount(entity.getDiscount())
                .enabled(entity.isEnabled())
                .currencyCode(entity.getCurrencyCode());
    }
}
