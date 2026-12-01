package ch.admin.bazg.prezius.billing.application.implementation.cancelexpiredinvoices;

import ch.admin.bazg.prezius.billing.application.exception.CorrectionBusinessIdCollisionException;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelExpiredInvoicesUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.FindExpiredInvoicesPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectPendingSalesOrderException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
class CancelExpiredInvoicesHandler implements CancelExpiredInvoicesUseCase {

    private final FindExpiredInvoicesPort findExpiredInvoicesPort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    @Retryable(retryFor = CorrectionBusinessIdCollisionException.class, maxAttempts = 3)
    @Transactional
    public void process() {
        final LocalDate today = LocalDate.now();
        log.info("CancelExpiredInvoicesUseCase: Starting expired invoice cancellation processing. Today: {}", today);

        final List<Invoice> expiredInvoices = findExpiredInvoicesPort.findExpiredInvoices(today);

        expiredInvoices.forEach(this::cancelExpiredInvoice);

        log.info("CancelExpiredInvoicesUseCase: Completed expired invoice cancellation processing. Canceled {} invoices", expiredInvoices.size());
    }

    private void cancelExpiredInvoice(final Invoice invoice) {
        try {
            invoice.cancel("Payment due date has passed");
        } catch (final CannotCorrectPendingSalesOrderException e) {
            log.warn("Cannot cancel expired invoice {}: {}", invoice.getBusinessId(), e.getMessage());
            return;
        }
        storeInvoicePort.storeCorrection(invoice);

        publishTransactionalEventsPort.publishInvoiceExpiredEvent(invoice);
        if (invoice.hasRequestedCorrection()) {
            publishSalesOrderCommandService.publishCorrection(invoice);
        }

        log.info("Expired invoice {} successfully canceled", invoice.getBusinessId());
    }
}

