package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarCreateSalesOrderCommand;
import ch.admin.bazg.prezius.PreziusBillingCreatedEvent;
import ch.admin.bazg.prezius.PreziusInvoiceCreatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.billing.domain.valueobjects.order.Order;
import ch.admin.bazg.prezius.event.PreziusInvoicingFinishedEvent;
import ch.admin.bazg.prezius.event.PreziusInvoicingNotRequiredEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bazg.prezius.event.invoice.BillableReference;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaMessageAdapter implements PublishTransactionalEventsPort {

    private final TransactionalOutbox outbox;

    @Override
    public void publishInvoicingFinishedEvent(final String orderBusinessId) {
        final var event = PreziusInvoicingFinishedEventBuilder
                .create()
                .orderBusinessId(orderBusinessId)
                .idempotenceId(orderBusinessId)
                .build();

        outbox.sendMessage(event, PreziusInvoicingFinishedEvent.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PreziusInvoicingFinishedEvent.TypeRef.DEFAULT_TOPIC, orderBusinessId);
    }

    @Override
    public void publishCreateSalesOrderCommand(final Invoice invoice, final InvoiceRecipient businessPartner, final BusinessPartner intermediaryBusinessPartner, final boolean isRetry) {
        this.publishCreateSalesOrderCommand(invoice, businessPartner, intermediaryBusinessPartner, isRetry, false);
    }

    @Override
    public void publishCreateSalesOrderCommand(final Invoice invoice, final InvoiceRecipient businessPartner, final BusinessPartner intermediaryBusinessPartner, final boolean isRetry, final boolean correction) {
        final String idempotenceId;
        if (correction) {
            final String correctionBusinessId = invoice.getCorrection().getBusinessId();
            idempotenceId = isRetry ?
                    "%s_retry_%s".formatted(correctionBusinessId, LocalDateTime.now()) :
                    correctionBusinessId;
        } else {
            idempotenceId = isRetry ?
                    "%s_retry_%s".formatted(invoice.getBusinessId(), LocalDateTime.now()) :
                    invoice.getBusinessId();
        }
        final List<Billing> billings = invoice.getInvoiceItems().stream().map(InvoiceItem::getBilling).toList();
        final List<HallmarkingBilling> hallmarkingBillings = billings.stream()
                .filter(HallmarkingBilling.class::isInstance)
                .map(HallmarkingBilling.class::cast)
                .toList();
        final List<AnalysisBilling> analysisBillings = billings.stream()
                .filter(AnalysisBilling.class::isInstance)
                .map(AnalysisBilling.class::cast)
                .toList();
        final ApplicationBilling applicationBilling = billings.stream()
                .filter(ApplicationBilling.class::isInstance)
                .map(ApplicationBilling.class::cast)
                .findFirst()
                .orElse(null);
        final ManualBilling manualBilling = billings.stream()
                .filter(ManualBilling.class::isInstance)
                .map(ManualBilling.class::cast)
                .findFirst()
                .orElse(null);
        final RegistrationBilling registrationBilling = billings.stream()
                .filter(RegistrationBilling.class::isInstance)
                .map(RegistrationBilling.class::cast)
                .findFirst()
                .orElse(null);


        final PajarCreateSalesOrderCommand event = PajarCreateSalesOrderCommandBuilder
                .builder()
                .idempotenceId(idempotenceId)
                .correction(correction)
                .invoice(invoice)
                .hallmarkingBillings(hallmarkingBillings)
                .analysisBillings(analysisBillings)
                .applicationBilling(applicationBilling)
                .manualBilling(manualBilling)
                .registrationBilling(registrationBilling)
                .businessPartner(businessPartner)
                .intermediaryBusinessPartner(intermediaryBusinessPartner)
                .controlOffice(invoice.getOffice())
                .build();

        outbox.sendMessage(event, PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC, invoice.getBusinessId());
    }

    @Override
    public void publishInvoiceCreatedEvent(final Invoice invoice) {
        final PreziusInvoiceCreatedEvent event = PreziusInvoiceCreatedEventBuilder
                .create()
                .idempotenceId(invoice.getId().toString()) // since an invoice for an order is only created once, the ID can be used here
                .setInvoiceId(invoice.getId())
                .setBusinessPartnerId(invoice.getBusinessPartnerId())
                .setIntermediaryBusinessPartnerId(invoice.getIntermediaryBusinessPartnerId())
                .setControlOffice(invoice.getOffice())
                .build();

        outbox.sendMessage(event, PreziusInvoiceCreatedEvent.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PreziusInvoiceCreatedEvent.TypeRef.DEFAULT_TOPIC, invoice.getId());
    }

    @Override
    public void publishInvoiceExpiredEvent(final Invoice invoice) {
        final var billableKind = InvoiceEventBillableKindMapper.map(invoice.getBillableKind());
        final var billableReferences = invoice.getInvoiceItems().stream()
                .map(invoiceItem -> BillableReference.newBuilder()
                        .setBillableId(invoiceItem.getBillableId().toString())
                        .setBillableKind(billableKind)
                        .setType(invoiceItem.getBilling().getBillingType().toString())
                        .build()).toList();


        final PreziusInvoiceExpiredEvent event = PreziusInvoiceExpiredEventBuilder
                .create()
                .idempotenceId(invoice.getId().toString() + LocalDateTime.now())
                .setBillableReferences(billableReferences)
                .build();

        outbox.sendMessage(event, PreziusInvoiceExpiredEvent.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PreziusInvoiceExpiredEvent.TypeRef.DEFAULT_TOPIC, invoice.getId());
    }

    @Override
    public void publishInvoicingNotRequiredEvent(final Order order) {
        final var event = PreziusInvoicingNotRequiredEventBuilder
                .create()
                .setOrder(order)
                .idempotenceId(order.orderId().toString())
                .build();

        outbox.sendMessage(event, PreziusInvoicingNotRequiredEvent.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PreziusInvoicingNotRequiredEvent.TypeRef.DEFAULT_TOPIC, order.orderId());
    }

    @Override
    public void publishBillingCreatedEvent(final Billing billing) {
        final var event = PreziusBillingCreatedEventBuilder
                .create()
                .billingType(billing.getBillingType())
                .billableBusinessId(billing.getInvoiceItem().getBillableBusinessId())
                .billableId(billing.getInvoiceItem().getBillableId().toString())
                .businessPartnerId(billing.getInvoiceItem().getBusinessPartnerId())
                .controlOffice(billing.getInvoiceItem().getOffice().name())
                .invoiceId(billing.getInvoiceItem().getInvoice() != null ? billing.getInvoiceItem().getInvoice().getId().toString() : null)
                .idempotenceId(billing.getInvoiceItem().getBillableId().toString())
                .build();

        outbox.sendMessage(event, PreziusBillingCreatedEvent.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PreziusBillingCreatedEvent.TypeRef.DEFAULT_TOPIC, billing.getInvoiceItem().getBillableId());
    }

    @Override
    public void publishInvoicePaidEvent(final Invoice invoice) {
        final var event = PreziusInvoicePaidEventBuilder
                .create()
                .invoice(invoice)
                .idempotenceId(invoice.getId().toString())
                .build();

        outbox.sendMessage(event, PreziusInvoicePaidEvent.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PreziusInvoicePaidEvent.TypeRef.DEFAULT_TOPIC, invoice.getId());
    }

    @Override
    public void publishInvoiceDocumentUploadedEvent(final Invoice invoice, final String invoiceDocumentLink) {
        final var event = PreziusInvoiceDocumentUploadedEventBuilder
                .create()
                .invoice(invoice)
                .documentLink(invoiceDocumentLink)
                .idempotenceId(invoice.getId().toString())
                .build();

        outbox.sendMessage(event, PreziusInvoiceDocumentUploadedEvent.TypeRef.DEFAULT_TOPIC);
        log.info("Sent {}: {}.", PreziusInvoiceDocumentUploadedEvent.TypeRef.DEFAULT_TOPIC, invoice.getId());
    }
}
