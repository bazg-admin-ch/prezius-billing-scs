package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.MarkInvoiceAsPaidUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class MarkInvoiceAsPaidHandler implements MarkInvoiceAsPaidUseCase {

    private final GetInvoicePort getInvoicePort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    public void process(final String externalInvoiceId, final LocalDateTime paidAt) {
        getInvoicePort.findByExternalInvoiceId(externalInvoiceId).ifPresentOrElse(
                invoice -> markAsPaid(invoice, externalInvoiceId, paidAt),
                () -> ignoreCorrectionOrThrow(externalInvoiceId));
    }

    private void markAsPaid(final Invoice invoice, final String externalInvoiceId, final LocalDateTime paidAt) {
        invoice.markAsPaid(paidAt);
        storeInvoicePort.store(invoice);

        publishTransactionalEventsPort.publishInvoicePaidEvent(invoice);

        log.info("Marked invoice {} with externalInvoiceId {} as PAID",
                 invoice.getId(), externalInvoiceId);
    }

    private void ignoreCorrectionOrThrow(final String externalInvoiceId) {
        getInvoicePort.findByCorrectionExternalInvoiceId(externalInvoiceId).ifPresentOrElse(
                correctionInvoice -> log.info("Ignoring payment of the correction of invoice {} with external invoice id {}",
                        correctionInvoice.getBusinessId(), externalInvoiceId),
                () -> {
                    throw new InvoiceByExternalInvoiceIdNotFoundException(externalInvoiceId);
                });
    }
}

