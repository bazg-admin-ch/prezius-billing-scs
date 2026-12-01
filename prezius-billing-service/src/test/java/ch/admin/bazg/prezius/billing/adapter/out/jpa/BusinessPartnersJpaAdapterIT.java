package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class BusinessPartnersJpaAdapterIT extends ITPersistenceBase {

    private final BusinessPartnersJpaAdapter adapterUnderTest;

    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void getAllByIds_whenIdsPassed_thenReturnList() {

        final var businessPartner1 = storageHelper.store(
                businessPartnerGenerator.generate(bp -> bp.id(UUID.randomUUID().toString())));
        final var businessPartner2 = storageHelper.store(
                businessPartnerGenerator.generate(bp -> bp.id(UUID.randomUUID().toString())));
        final var businessPartner3 = storageHelper.store(
                businessPartnerGenerator.generate(bp -> bp.id(UUID.randomUUID().toString())));
        final var businessPartnerNotToFind = storageHelper.store(
                businessPartnerGenerator.generate(bp -> bp.id(UUID.randomUUID().toString())));

        final var result = adapterUnderTest.getAllByIds(List.of(businessPartner1.getId(), businessPartner2.getId(), businessPartner3.getId()));

        assertThat(result)
                .hasSize(3)
                .map(BusinessPartner::getId)
                .contains(businessPartner1.getId(), businessPartner2.getId(), businessPartner3.getId())
                .doesNotContain(businessPartnerNotToFind.getId());

    }

}