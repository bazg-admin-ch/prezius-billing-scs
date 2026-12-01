package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Transactional
class BusinessPartnersJpaAdapter implements GetBusinessPartnersLocalPort, StoreBusinessPartnersPort {

    private final BusinessPartnerRepository businessPartnerRepository;

    @Override
    @TransactionalReadReplica
    public List<BusinessPartner> getAll() {
        return businessPartnerRepository.findAll();
    }

    @Override
    @TransactionalReadReplica
    public List<BusinessPartner> getAllByIds(final List<String> businessPartnerIds) {
        return businessPartnerRepository.findAllByIdIn(businessPartnerIds);
    }

    @Override
    @TransactionalReadReplica
    public Optional<BusinessPartner> getById(final String businessPartnerId) {
        return businessPartnerRepository.findById(businessPartnerId);
    }

    @Override
    public void storeOne(final BusinessPartner businessPartner) {
        businessPartnerRepository.save(businessPartner);
    }

    @Override
    public void storeAll(final List<BusinessPartner> businessPartners) {
        businessPartnerRepository.saveAll(businessPartners);
    }
}
