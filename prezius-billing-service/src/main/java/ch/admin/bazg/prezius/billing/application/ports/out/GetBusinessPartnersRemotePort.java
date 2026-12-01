package ch.admin.bazg.prezius.billing.application.ports.out;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;

import java.util.List;
import java.util.Optional;

public interface GetBusinessPartnersRemotePort {

    List<BusinessPartner> getAll();

    Optional<BusinessPartner> getById(String businessPartnerId);
}
