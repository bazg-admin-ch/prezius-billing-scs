package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;

import java.util.List;
import java.util.Optional;

public interface GetBusinessPartnersLocalPort {

    List<BusinessPartner> getAll();

    List<BusinessPartner> getAllByIds(List<String> businessPartnerIds);

    Optional<BusinessPartner> getById(String businessPartnerId);
}
