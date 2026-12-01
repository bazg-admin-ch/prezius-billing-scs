package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BusinessPartnerRepository extends JpaRepository<BusinessPartner, String> {

    List<BusinessPartner> findAllByIdIn(List<String> ids);
}
