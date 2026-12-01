package pl.wrona.webserver.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface RegisterAccountClaimRepository extends JpaRepository<RegisterAccountClaimEntity, Long> {

    boolean existsByEmailIgnoreCaseAndAgencyRegisteredFalseAndCreatedAtAfter(String email, LocalDateTime moment);

    boolean existsByCountryCodeAndTaxNumberAndAgencyRegisteredFalseAndCreatedAtAfter(String countryCode, String taxNumber, LocalDateTime moment);
}
