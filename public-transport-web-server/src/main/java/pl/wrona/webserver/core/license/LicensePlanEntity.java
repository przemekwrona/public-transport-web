package pl.wrona.webserver.core.license;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "license_plan")
public class LicensePlanEntity {

    @Id
    @Column(name = "license_plan_id")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "license_plan_id_seq")
    @SequenceGenerator(name = "license_plan_id_seq", sequenceName = "license_plan_id_seq", allocationSize = 1)
    private Long licensePlanId;

    @Column(name = "license_name", nullable = false, length = 255)
    private String licenseName;

    @Enumerated(EnumType.STRING)
    @Column(name = "name", nullable = false, length = 32)
    private LicensePlanName name;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "expired_at", nullable = false)
    private LocalDateTime expiredAt;

    @Column(name = "period_in_months", nullable = false)
    private int periodInMonths;

    @Column(name = "max_routes", nullable = false)
    private int maxRoutes;

    @Column(name = "max_trips", nullable = false)
    private int maxTrips;

    @Column(name = "max_calendars", nullable = false)
    private int maxCalendars;

    @Column(name = "max_brigades", nullable = false)
    private int maxBrigades;

    @Column(name = "price_monthly", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceMonthly;

    @Column(name = "price_yearly", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceYearly;

    @Column(name = "discount", nullable = false)
    private int discount;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

}
