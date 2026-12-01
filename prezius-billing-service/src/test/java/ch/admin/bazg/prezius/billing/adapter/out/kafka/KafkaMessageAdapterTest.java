package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarCreateSalesOrderCommand;
import ch.admin.bazg.prezius.BillingType;
import ch.admin.bazg.prezius.PreziusBillingCreatedEvent;
import ch.admin.bazg.prezius.PreziusInvoiceCreatedEvent;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bazg.prezius.event.PreziusInvoicingFinishedEvent;
import ch.admin.bazg.prezius.event.PreziusInvoicingNotRequiredEvent;
import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_RESPONSIBILITY_MARK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class KafkaMessageAdapterTest {

    @Mock
    private TransactionalOutbox transactionalOutbox;

    @InjectMocks
    private KafkaMessageAdapter adapterUnderTest;

    private final HallmarkingOrderGenerator hallmarkingOrderGenerator = new HallmarkingOrderGenerator();
    private final AnalysisOrderGenerator analysisOrderGenerator = new AnalysisOrderGenerator();
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();
    private static final String SAP_MATERIAL_PREFIX = "000000000";
    private static final String CORRECTION_BUSINESS_ID = "261111-PMIC-08-000001";

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void publishInvoicingFinishedEvent_whenOrderBusinessIdIsSet_thenPublishEvent() {
        adapterUnderTest.publishInvoicingFinishedEvent("oid");

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoicingFinishedEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoicingFinishedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getOrderBusinessId()).isEqualTo("oid");
    }

    @Test
    void publishInvoiceCreatedEvent_whenInvoiceIsSet_thenPublishEvent() {
        final var invoice = InvoiceGenerator.generate(i -> i.id(UUID.randomUUID()));
        adapterUnderTest.publishInvoiceCreatedEvent(invoice);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoiceCreatedEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoiceCreatedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(invoice.getId().toString());
        assertThat(eventArgumentCaptor.getValue().getReferences().getInvoiceReference().getInvoiceId()).isEqualTo(invoice.getId().toString());
        assertThat(eventArgumentCaptor.getValue().getReferences().getBusinessPartnerAndIntermediaryReference()
                                      .getBusinessPartnerId()).isEqualTo(invoice.getBusinessPartnerId());
        assertThat(eventArgumentCaptor.getValue().getReferences().getBusinessPartnerAndIntermediaryReference()
                                      .getIntermediaryBusinessPartnerId()).isEqualTo(invoice.getIntermediaryBusinessPartnerId());
        assertThat(eventArgumentCaptor.getValue().getReferences().getControlOfficeReference().getControlOffice()).isEqualTo(invoice.getOffice().name());
    }

    @Test
    void publishCreateSalesOrderCommand_whenInvoiceHasOneHallmarkingAndOneAnalysisOrderBilling_thenPublishEventWithTwoInvoiceItems() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                .id(UUID.randomUUID())
                .invoiceItems(List.of(
                        InvoiceItemGenerator.generateForHallmarking(),
                        InvoiceItemGenerator.generateForAnalysis())));
        final var businessPartner = businessPartnerGenerator.generate();
        adapterUnderTest.publishCreateSalesOrderCommand(invoice, businessPartner, null, false);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PajarCreateSalesOrderCommand.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getPayload().getSalesOrderRequestId()).isEqualTo(invoice.getId().toString());
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getOrderHeaderIn().getDocType()).isEqualTo("ZKP0");
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getOrderPartners().getPartnNumb())
                .isEqualTo(businessPartner.getId());
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getInvoicingItems()).hasSize(6);
    }

    @Test
    void publishCreateSalesOrderCommand_whenInvoiceHasOneApplicationBilling_thenPublishEventWithOneInvoiceItem() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication())));
        final var businessPartner = businessPartnerGenerator.generate();
        adapterUnderTest.publishCreateSalesOrderCommand(invoice, businessPartner, null, false);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PajarCreateSalesOrderCommand.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getPayload().getSalesOrderRequestId()).isEqualTo(invoice.getId().toString());
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getOrderHeaderIn().getDocType()).isEqualTo("ZKP0");
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getPartners().getFirst().getPartnNumb())
                .isEqualTo(businessPartner.getId());
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getInvoicingItems()).hasSize(1);
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getInvoicingItems().getFirst().getOrderItemsIn().getMaterial()).isEqualTo(MATERIAL_RESPONSIBILITY_MARK);
    }

    @Test
    void publishCreateSalesOrderCommand_whenCorrection_thenPublishEventWithCorrectionBusinessIdAsIdempotenceId() {
        final var correction = InvoiceCorrection.builder()
                .salesOrderRequestId(UUID.randomUUID())
                .businessId(CORRECTION_BUSINESS_ID)
                .referencedSapSalesOrderId("0531811852")
                .positionCorrectionSnapshot(new PositionCorrectionSnapshot(List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), new BigDecimal("80.00")))))
                .status(InvoiceCorrectionStatus.REQUESTED)
                .build();
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .sapSalesOrderId("0531811852")
                        .correction(correction)
                        .invoiceItems(List.of()));
        final var businessPartner = businessPartnerGenerator.generate();
        adapterUnderTest.publishCreateSalesOrderCommand(invoice, businessPartner, null, false, true);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PajarCreateSalesOrderCommand.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getPayload().getSalesOrderRequestId()).isEqualTo(correction.getSalesOrderRequestId().toString());
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getOrderHeaderIn().getDocType()).isEqualTo("ZKP5");
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getOrderHeaderIn().getPurchNoC()).isEqualTo(CORRECTION_BUSINESS_ID);
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getPartners().getFirst().getPartnNumb())
                .isEqualTo(businessPartner.getId());
        assertThat(eventArgumentCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(CORRECTION_BUSINESS_ID);
        assertThat(eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getInvoicingItems()).hasSize(2);
    }

    @Test
    void publishCreateSalesOrderCommand_whenCorrectionRetry_thenPublishEventWithCorrectionRetryIdempotenceId() {
        final var correction = InvoiceCorrection.builder()
                .salesOrderRequestId(UUID.randomUUID())
                .businessId(CORRECTION_BUSINESS_ID)
                .referencedSapSalesOrderId("0531811852")
                .positionCorrectionSnapshot(new PositionCorrectionSnapshot(List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), BigDecimal.ZERO))))
                .status(InvoiceCorrectionStatus.REQUESTED)
                .build();
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .sapSalesOrderId("0531811852")
                        .correction(correction)
                        .invoiceItems(List.of()));
        final var businessPartner = businessPartnerGenerator.generate();
        adapterUnderTest.publishCreateSalesOrderCommand(invoice, businessPartner, null, true, true);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PajarCreateSalesOrderCommand.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getPayload().getSalesOrderRequestId()).isEqualTo(correction.getSalesOrderRequestId().toString());
        assertThat(eventArgumentCaptor.getValue().getIdentity().getIdempotenceId())
                .matches(Pattern.quote(CORRECTION_BUSINESS_ID + "_retry_") + ".+");
    }

    @Test
    void publishInvoicingNotRequiredEvent_whenAnalysisOrderPassed_thenPublishEvent() {
        final var order = analysisOrderGenerator.generate();

        adapterUnderTest.publishInvoicingNotRequiredEvent(order);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoicingNotRequiredEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoicingNotRequiredEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getOrderId())
                .isEqualTo(order.orderId().toString());
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getOrderBusinessId())
                .isEqualTo(order.orderBusinessId());
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getType())
                .isEqualTo(OrderType.ANALYSIS.name());
    }

    @Test
    void publishInvoicingNotRequiredEvent_whenHallmarkingOrderPassed_thenPublishEvent() {
        final var order = hallmarkingOrderGenerator.generate();

        adapterUnderTest.publishInvoicingNotRequiredEvent(order);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoicingNotRequiredEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoicingNotRequiredEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getOrderId())
                .isEqualTo(order.orderId().toString());
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getOrderBusinessId())
                .isEqualTo(order.orderBusinessId());
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getType())
                .isEqualTo(OrderType.HALLMARKING.name());
    }

    @Test
    void publishBillingCreatedEvent_whenAnalysisOrderPassed_thenPublishEvent() {
        final var invoiceId = UUID.randomUUID();
        final var invoice = InvoiceGenerator.generate(b -> b.id(invoiceId));
        final var invoiceItem = InvoiceItemGenerator.generateForAnalysis(b -> b.invoice(invoice));
        final var billing = BillingGenerator.generateForAnalysis(b -> b.invoiceItem(invoiceItem));

        adapterUnderTest.publishBillingCreatedEvent(billing);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusBillingCreatedEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusBillingCreatedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getType())
                .isEqualTo(BillingType.ANALYSIS_ORDER.name());
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getBillingType())
                .isEqualTo(BillingType.ANALYSIS_ORDER);
        assertThat(eventArgumentCaptor.getValue().getReferences().getBusinessPartnerReference().getBusinessPartnerId())
                .isEqualTo(billing.getInvoiceItem().getBusinessPartnerId());
        assertThat(eventArgumentCaptor.getValue().getReferences().getBusinessPartnerReference().getControlOffice())
                .isEqualTo(billing.getInvoiceItem().getOffice().name());
        assertThat(eventArgumentCaptor.getValue().getReferences().getInvoiceReference().getInvoiceId())
                .isEqualTo(invoiceId.toString());
    }

    @Test
    void publishBillingCreatedEvent_whenHallmarkingOrderPassed_thenPublishEvent() {
        final var invoiceId = UUID.randomUUID();
        final var invoice = InvoiceGenerator.generate(b -> b.id(invoiceId));
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(b -> b.invoice(invoice));
        final var billing = BillingGenerator.generateForHallmarking(b -> b.invoiceItem(invoiceItem));

        adapterUnderTest.publishBillingCreatedEvent(billing);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusBillingCreatedEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusBillingCreatedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getType())
                .isEqualTo(BillingType.HALLMARKING_ORDER.name());
        assertThat(eventArgumentCaptor.getValue().getReferences().getOrderReference().getBillingType())
                .isEqualTo(BillingType.HALLMARKING_ORDER);
        assertThat(eventArgumentCaptor.getValue().getReferences().getBusinessPartnerReference().getBusinessPartnerId())
                .isEqualTo(billing.getInvoiceItem().getBusinessPartnerId());
        assertThat(eventArgumentCaptor.getValue().getReferences().getBusinessPartnerReference().getControlOffice())
                .isEqualTo(billing.getInvoiceItem().getOffice().name());
        assertThat(eventArgumentCaptor.getValue().getReferences().getInvoiceReference().getInvoiceId())
                .isEqualTo(invoiceId.toString());
    }

    @Test
    void publishInvoicePaidEvent_whenApplicationInvoicePassed_thenPublishEvent() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .paidAt(LocalDateTime.now())
                        .id(UUID.randomUUID())
                        .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.APPLICATION)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication())));

        adapterUnderTest.publishInvoicePaidEvent(invoice);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoicePaidEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoicePaidEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getBillableReferences()).hasSize(1);
    }

    @Test
    void publishInvoiceDocumentUploadedEvent_whenApplicationInvoicePassed_thenPublishEvent() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.APPLICATION)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication())));
        final var documentLink = "https://example.com/invoice.pdf";

        adapterUnderTest.publishInvoiceDocumentUploadedEvent(invoice, documentLink);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoiceDocumentUploadedEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoiceDocumentUploadedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getBillableReferences()).hasSize(1);
        assertThat(eventArgumentCaptor.getValue().getReferences().getDocumentReference().getLink()).isEqualTo(documentLink);
    }

    @Test
    void publishInvoiceExpiredEvent_whenInvoiceWithMultipleItems_thenPublishEventWithAllBillableReferences() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .invoiceItems(List.of(
                                InvoiceItemGenerator.generateForHallmarking(),
                                InvoiceItemGenerator.generateForAnalysis())));

        adapterUnderTest.publishInvoiceExpiredEvent(invoice);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoiceExpiredEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoiceExpiredEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getBillableReferences()).hasSize(2);
        assertThat(eventArgumentCaptor.getValue().getReferences().getBillableReferences())
                .allMatch(ref -> ref.getBillableKind() != null);
        assertThat(eventArgumentCaptor.getValue().getReferences().getBillableReferences())
                .allMatch(ref -> ref.getBillableId() != null);
        assertThat(eventArgumentCaptor.getValue().getReferences().getBillableReferences())
                .allMatch(ref -> ref.getType() != null);
    }

    @ParameterizedTest
    @EnumSource(ch.admin.bazg.prezius.billing.domain.BillableKind.class)
    void publishInvoiceExpiredEvent_whenBillableKindIsSupported_thenPublishEvent(
            final ch.admin.bazg.prezius.billing.domain.BillableKind billableKind) {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .billableKind(billableKind));

        adapterUnderTest.publishInvoiceExpiredEvent(invoice);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PreziusInvoiceExpiredEvent.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PreziusInvoiceExpiredEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getReferences().getBillableReferences().getFirst().getBillableKind())
                .isEqualTo(BillableKind.valueOf(billableKind.name()));
    }

    @Test
    void publishCreateSalesOrderCommand_whenRetry_thenPublishEventWithRetryIdempotenceId() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication())));
        final var businessPartner = businessPartnerGenerator.generate();

        adapterUnderTest.publishCreateSalesOrderCommand(invoice, businessPartner, null, true);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PajarCreateSalesOrderCommand.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getIdentity().getIdempotenceId())
                .startsWith(invoice.getBusinessId() + "_retry_");
        assertThat(eventArgumentCaptor.getValue().getPayload().getSalesOrderRequestId()).isEqualTo(invoice.getId().toString());
    }

    @Test
    void publishCreateSalesOrderCommand_whenNotRetry_thenPublishEventWithBusinessIdAsIdempotenceId() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication())));
        final var businessPartner = businessPartnerGenerator.generate();

        adapterUnderTest.publishCreateSalesOrderCommand(invoice, businessPartner, null, false);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PajarCreateSalesOrderCommand.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getIdentity().getIdempotenceId())
                .isEqualTo(invoice.getBusinessId());
    }

    @Test
    void publishCreateSalesOrderCommand_whenInvoiceHasManualBilling_thenPublishEventWithManualBillingItems() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForManual())));
        final var businessPartner = businessPartnerGenerator.generate();

        adapterUnderTest.publishCreateSalesOrderCommand(invoice, businessPartner, null, false);

        final var eventArgumentCaptor = ArgumentCaptor.forClass(PajarCreateSalesOrderCommand.class);
        verify(transactionalOutbox).sendMessage(eventArgumentCaptor.capture(), eq(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(eventArgumentCaptor.getValue().getPayload().getSalesOrderRequestId()).isEqualTo(invoice.getId().toString());
        final var invoicingItems = eventArgumentCaptor.getValue().getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(invoicingItems).hasSize(1);
        assertThat(invoicingItems.getFirst().getOrderItemsIn().getMaterial())
                .isEqualTo(SAP_MATERIAL_PREFIX + FeeRubric.OTHER_SERVICES_WITH_VAT.getMaterialNumber());
    }

}
