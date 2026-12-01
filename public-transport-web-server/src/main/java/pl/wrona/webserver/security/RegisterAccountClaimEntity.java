package pl.wrona.webserver.security;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "app_user_register_claim")
public class RegisterAccountClaimEntity {

    @Id
    @Column(name = "app_user_register_claim_id")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "app_user_register_claim_id_seq")
    @SequenceGenerator(name = "app_user_register_claim_id_seq", sequenceName = "app_user_register_claim_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "legal_entity_name", nullable = false, length = 255)
    private String entityName;

    @Column(name = "tax_country_code", nullable = false, length = 3)
    private String countryCode;

    @Column(name = "tax_number", nullable = false, length = 10)
    private String taxNumber;

    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Column(name = "email_domain", nullable = false, length = 255)
    private String emailDomain;

    @Column(name = "phone_dial_code", nullable = false, length = 4)
    private String phoneDialCode;

    @Column(name = "phone_number", length = 15)
    private String phone;

    @Column(name = "bus_line_count", nullable = false)
    private Integer busLineCount;

    @Column(name = "agency_registered", nullable = false)
    private boolean agencyRegistered;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "ip_address", nullable = false, length = 45)
    private String ipAddress;
}
