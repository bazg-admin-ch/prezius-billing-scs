package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SetExternalInvoiceDocumentIdUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
class SetExternalInvoiceDocumentIdHandler implements SetExternalInvoiceDocumentIdUseCase {

    private final GetInvoicePort getInvoicePort;
    private final SendNotificationPort sendNotificationPort;
    private final GetDocumentDeeplinkPort getDocumentDeeplinkPort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Override
    public void process(final String externalInvoiceId, final String invoiceDocumentId) {
        getInvoicePort.findByExternalInvoiceId(externalInvoiceId).ifPresentOrElse(
                invoice -> updateExternalInvoiceDocumentId(invoice, invoiceDocumentId),
                () -> ignoreCorrectionOrThrow(externalInvoiceId));
    }

    private void ignoreCorrectionOrThrow(final String externalInvoiceId) {
        getInvoicePort.findByCorrectionExternalInvoiceId(externalInvoiceId).ifPresentOrElse(
                correctionInvoice -> log.info("Ignoring invoice document of the correction of invoice {} with external invoice id {}",
                        correctionInvoice.getBusinessId(), externalInvoiceId),
                () -> {
                    throw new InvoiceByExternalInvoiceIdNotFoundException(externalInvoiceId);
                });
    }

    private void updateExternalInvoiceDocumentId(final Invoice invoice, final String invoiceDocumentId) {
        invoice.updateExternalInvoiceDocumentId(invoiceDocumentId);
        final String invoiceDocumentDeeplink = getInvoiceDocumentDeeplink(invoice);
        sendInvoiceAvailableNotification(invoice, invoiceDocumentDeeplink);
        publishTransactionalEventsPort.publishInvoiceDocumentUploadedEvent(invoice, invoiceDocumentDeeplink);
    }

    private void sendInvoiceAvailableNotification(final Invoice invoice, final String invoiceDocumentDeeplink) {
        final var purchaseRegistrationInvoiceItem = invoice.getInvoiceItems().stream()
                .filter(invoiceItem -> invoiceItem.getBilling().getBillingType() == Billing.BillingType.APPLICATION)
                .filter(invoiceItem -> ((ApplicationBilling) invoiceItem.getBilling()).getRegistrationDetailType() == LicenceType.PURCHASE_REGISTRATION)
                .findFirst();

        purchaseRegistrationInvoiceItem.ifPresentOrElse(
                invoiceItem -> sendNotificationPort.sendPurchaseRegistrationInvoiceNotification(
                        invoice,
                        invoiceItem.getBillableBusinessId(),
                        invoiceDocumentDeeplink),
                () -> sendNotificationPort.sendNewInvoiceAvailableNotification(invoice, invoiceDocumentDeeplink));
    }

    private String getInvoiceDocumentDeeplink(final Invoice invoice) {
        return StringUtils.hasText(invoice.getExternalInvoiceDocumentId())
                ? getDocumentDeeplinkPort.getInvoiceDocumentLink(invoice.getExternalInvoiceDocumentId())
                : null;
    }
}
