package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetBusinessPartnersQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class GetBusinessPartnersHandler implements GetBusinessPartnersQuery {

    private final GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;

    @Override
    public List<BusinessPartner> getBusinessPartners(final AuthorizationInfo authorizationInfo) {
        return getBusinessPartnersLocalPort.getAll().stream().filter(bp -> canAccess(authorizationInfo, bp)).toList();
    }

    private boolean canAccess(final AuthorizationInfo authorizationInfo, final BusinessPartner businessPartner) {
        return authorizationInfo.canAccessAll()
                || hasAllowedTenant(businessPartner, authorizationInfo.allowedTenants())
                || authorizationInfo.allowedBusinessPartners().contains(businessPartner.getId());

    }

    private boolean hasAllowedTenant(final BusinessPartner businessPartner, final List<Tenant> allowedTenants) {
        return businessPartner.getControlOfficeGroup().getTenants().stream()
                .anyMatch(allowedTenants::contains);
    }

}
