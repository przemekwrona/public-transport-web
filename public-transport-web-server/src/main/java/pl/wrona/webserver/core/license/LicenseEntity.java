package pl.wrona.webserver.core.license;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pl.wrona.webserver.core.agency.AgencyEntity;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "license")
public class LicenseEntity {

    @Id
    @Column(name = "license_id")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "license_id_seq")
    @SequenceGenerator(name = "license_id_seq", sequenceName = "license_id_seq", allocationSize = 1)
    private Long licenseId;

    @Column(name = "license_code", unique = true, length = 32)
    private String licenseCode;

    @ManyToOne
    @JoinColumn(name = "agency_id")
    private AgencyEntity agency;

    @ManyToOne
    @JoinColumn(name = "license_plan_id")
    private LicensePlanEntity plan;

    @Column(name = "start_at")
    private LocalDateTime startAt;

    @Column(name = "expired_at")
    private LocalDateTime expiredAt;

    @OneToOne
    @JoinColumn(name = "payment_id", unique = true)
    private PaymentEntity payment;

}
