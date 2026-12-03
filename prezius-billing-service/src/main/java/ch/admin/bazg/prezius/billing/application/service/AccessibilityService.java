package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccessibilityService {

    public void validateAccessibility(final AnalysisFee analysisFee, final AuthorizationInfo authorizationInfo) {
        this.validateAccessibility(analysisFee.getControlOffice(), "", "", authorizationInfo);
    }

    public void validateAccessibility(final HallmarkingOrder order, final AuthorizationInfo authorizationInfo) {
        this.validateAccessibility(order.controlOffice(), order.businessPartnerId(), order.intermediaryBusinessPartnerId(), authorizationInfo);
    }

    public void validateAccessibility(final AnalysisOrder order, final AuthorizationInfo authorizationInfo) {
        this.validateAccessibility(order.controlOffice(), order.businessPartnerId(), order.intermediaryBusinessPartnerId(), authorizationInfo);
    }

    public void validateAccessibility(final InvoiceItem invoiceItem, final AuthorizationInfo authorizationInfo) {
        this.validateAccessibility(invoiceItem.getOffice(), invoiceItem.getBusinessPartnerId(),
                                    invoiceItem.getIntermediaryBusinessPartnerId(), authorizationInfo);
    }

    public void validateAccessibility(final Invoice invoice, final AuthorizationInfo authorizationInfo) {
        this.validateAccessibility(invoice.getOffice(), null, null, authorizationInfo);
    }

    private void validateAccessibility(
            final ControlOffice controlOffice,
            final String businessPartnerId, final String intermediaryBusinessPartnerId,
            final AuthorizationInfo authorizationInfo) {
        if (!authorizationInfo.isAllowedToAccess(
                controlOffice.getTenant(),
                businessPartnerId,
                intermediaryBusinessPartnerId)) {
            throw new AccessDeniedException("Authenticated user is not allowed to access order");
        }
    }
}
