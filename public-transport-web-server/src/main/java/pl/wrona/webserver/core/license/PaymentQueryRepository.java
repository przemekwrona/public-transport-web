package pl.wrona.webserver.core.license;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentQueryRepository extends JpaRepository<PaymentEntity, Long> {

    Optional<PaymentEntity> findByLicense(LicenseEntity license);

}
