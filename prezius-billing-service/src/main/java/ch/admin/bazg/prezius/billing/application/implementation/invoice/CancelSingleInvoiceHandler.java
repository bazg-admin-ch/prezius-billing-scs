package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.exception.CorrectionBusinessIdCollisionException;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelSingleInvoiceUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceItemByBillableIdNotFoundException;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class CancelSingleInvoiceHandler implements CancelSingleInvoiceUseCase {

    private final GetInvoiceItemPort getInvoiceItemPort;
    private final GetInvoicePort getInvoicePort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;
    private final AccessibilityService accessibilityService;

    @Override
    public void processByBillableId(final UUID billableId, final BillableKind billableKind, final String cancelReason) {
        final InvoiceItem foundInvoiceItem = getInvoiceItemPort.getByBillableIdAndKind(billableId, billableKind)
                                                               .orElseThrow(() -> new InvoiceItemByBillableIdNotFoundException(billableId, billableKind));

        this.cancelInvoice(foundInvoiceItem.getInvoice(), cancelReason);
    }

    @Override
    @Retryable(retryFor = CorrectionBusinessIdCollisionException.class, maxAttempts = 3)
    public void processByInvoiceId(final UUID invoiceId, final String cancelReason, final AuthorizationInfo authorizationInfo) {
        final Invoice invoice = getInvoicePort.findById(invoiceId)
                        .orElseThrow(() -> new InvoiceByIdNotFoundException(invoiceId));
        accessibilityService.validateAccessibility(invoice, authorizationInfo);
        if (invoice.getBillableKind() != BillableKind.MANUAL) {
            throw new CannotCorrectNonManualInvoiceException(invoice.getBusinessId(), invoice.getBillableKind());
        }

        this.cancelInvoice(invoice, cancelReason);
    }

    private void cancelInvoice(final Invoice storedInvoice, final String cancelReason) {
        storedInvoice.cancel(cancelReason);

        storeInvoicePort.storeCorrection(storedInvoice);

        if (storedInvoice.hasRequestedCorrection()) {
            publishSalesOrderCommandService.publishCorrection(storedInvoice);
        }

        log.info("Changed status of invoice {} to CANCELED", storedInvoice.getId());
    }
}
