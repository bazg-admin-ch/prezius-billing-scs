package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetBusinessPartnersHandlerIT extends ITBase {

    private final GetBusinessPartnersHandler handlerUnderTest;
    private final BusinessPartnerGenerator businessPartnerGenerator;

    @Test
    void whenGetBusinessPartners_thenReturnBusinessPartners() {
        final BusinessPartner expectedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("bpId")));

        final List<BusinessPartner> resultList = handlerUnderTest.getBusinessPartners(new AuthorizationInfo(true, null, List.of(Tenant.NE)));

        assertThat(resultList)
                .hasSize(1)
                .map(BusinessPartner::getId)
                .contains(expectedBusinessPartner.getId());

    }
}
