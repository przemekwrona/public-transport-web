package pl.wrona.webserver.core.license;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LicensePlanQueryRepository extends JpaRepository<LicensePlanEntity, Long> {

}
