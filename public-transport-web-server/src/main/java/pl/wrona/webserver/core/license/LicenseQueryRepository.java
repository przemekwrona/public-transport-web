package pl.wrona.webserver.core.license;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.wrona.webserver.core.agency.AgencyEntity;

import java.util.List;
import java.util.Optional;

@Repository
public interface LicenseQueryRepository extends JpaRepository<LicenseEntity, Long> {

    Optional<LicenseEntity> findByLicenseCode(String licenseCode);

    List<LicenseEntity> findByAgency(AgencyEntity agency);

}
