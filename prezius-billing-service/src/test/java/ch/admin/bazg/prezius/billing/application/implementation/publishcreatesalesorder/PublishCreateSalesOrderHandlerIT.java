package ch.admin.bazg.prezius.billing.application.implementation.publishcreatesalesorder;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class PublishCreateSalesOrderHandlerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "1000131417";
    private static final String SAP_SALES_ORDER_ID = "0531811852";
    private static final String SAP_CORRECTION_SALES_ORDER_ID = "0531811900";
    private static final int APPLICATION_PAYMENT_DUE_DAYS = 90;
    private final ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;
    @MockitoBean
    private GetHallmarkingOrderPort getHallmarkingOrderPort;
    @MockitoBean
    private GetAnalysisOrderPort getAnalysisOrderPort;

    private final PublishCreateSalesOrderHandler handlerUnderTest;

    @BeforeEach
    void initLogCapture() {
        logger.addAppender(listAppender);
        listAppender.start();
    }

    @AfterEach
    void tearDownLogCapture() {
        listAppender.stop();
        listAppender.list.clear();
        logger.detachAppender(listAppender);
    }

    @Test
    void process_whenRejectedCorrectionHasNoItems_thenResendCorrectionWithRetryStatusAndSameIds() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Invoice invoice = storeCorrectedInvoice(InvoiceStatus.CANCELED, InvoiceCorrectionStatus.REJECTED, List.of());
        final InvoiceCorrection originalCorrection = invoice.getCorrection();

        this.handlerUnderTest.process(List.of(invoice.getId()));

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(any(Invoice.class), any(BusinessPartner.class), eq(null), eq(true), eq(true));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
        final Invoice retriedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(retriedInvoice.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
        assertThat(retriedInvoice.getCorrection().getSalesOrderRequestId()).isEqualTo(originalCorrection.getSalesOrderRequestId());
        assertThat(retriedInvoice.getCorrection().getBusinessId()).isEqualTo(originalCorrection.getBusinessId());
        assertThat(retriedInvoice.getCorrection().getReferencedSapSalesOrderId()).isEqualTo(SAP_SALES_ORDER_ID);
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceCorrectionStatus.class, names = {"REQUESTED", "SALES_ORDER_CREATED"})
    void process_whenCorrectionIsInFlight_thenRefuseWithoutPublishing(final InvoiceCorrectionStatus correctionStatus) {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Invoice invoice = storeCorrectedInvoice(InvoiceStatus.CANCELED, correctionStatus, List.of());

        assertThrows(CreateSalesOrderResendFailedException.class, () -> this.handlerUnderTest.process(List.of(invoice.getId())));

        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        final Invoice unchangedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(unchangedInvoice.getCorrection().getStatus()).isEqualTo(correctionStatus);
    }

    @Test
    void process_whenCancelledInvoiceIsOfLegacyFormat_thenRefuseWithoutPublishing() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Invoice invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .office(ControlOffice.BASC)
                .status(InvoiceStatus.CANCELED)
                .correction(null)
                .invoiceItems(List.of())));

        assertThrows(CreateSalesOrderResendFailedException.class, () -> this.handlerUnderTest.process(List.of(invoice.getId())));

        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
    }

    @Test
    void process_whenOneCorrectionIsRefused_thenResendOtherCorrectionAndReportFailure() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Invoice refusedInvoice = storeCorrectedInvoice(InvoiceStatus.CANCELED, InvoiceCorrectionStatus.REQUESTED, List.of());
        final Invoice resendableInvoice = storeCorrectedInvoice(InvoiceStatus.CANCELED, InvoiceCorrectionStatus.REJECTED, List.of());

        assertThrows(CreateSalesOrderResendFailedException.class,
                () -> this.handlerUnderTest.process(List.of(refusedInvoice.getId(), resendableInvoice.getId())));

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                argThat(invoice -> invoice.getId().equals(resendableInvoice.getId())),
                any(BusinessPartner.class), eq(null), eq(true), eq(true));
        final Invoice retriedInvoice = invoiceRepository.findById(resendableInvoice.getId()).orElseThrow();
        assertThat(retriedInvoice.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
    }

    @Test
    void givenRejectedOriginalInvoice_whenProcess_thenRetryWithRequestedStatusAndWithoutCreatedEvent() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Invoice invoice = storeOriginalInvoice(InvoiceStatus.REJECTED);

        this.handlerUnderTest.process(List.of(invoice.getId()));

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(any(Invoice.class), any(BusinessPartner.class), eq(null), eq(true), eq(false));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
        assertThat(invoiceRepository.findById(invoice.getId()).orElseThrow().getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {"REQUESTED", "SALES_ORDER_CREATED", "PAID"})
    void givenOriginalInvoiceNotRejected_whenProcess_thenRefuseWithoutPublishing(final InvoiceStatus status) {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Invoice invoice = storeOriginalInvoice(status);

        final CreateSalesOrderResendFailedException exception = assertThrows(CreateSalesOrderResendFailedException.class,
                () -> this.handlerUnderTest.process(List.of(invoice.getId())));

        assertThat(exception.getMessage()).contains("invoice is in status " + status);
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        assertThat(invoiceRepository.findById(invoice.getId()).orElseThrow().getStatus()).isEqualTo(status);
    }

    @Test
    void givenInvoiceCanceledWhileRejected_whenProcess_thenRefuseWithoutPublishing() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Invoice rejectedInvoice = InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .office(ControlOffice.BASC)
                .status(InvoiceStatus.REJECTED)
                .correction(null));
        rejectedInvoice.cancel("canceled while rejected");
        final Invoice invoice = storageHelper.store(rejectedInvoice);

        final CreateSalesOrderResendFailedException exception = assertThrows(CreateSalesOrderResendFailedException.class,
                () -> this.handlerUnderTest.process(List.of(invoice.getId())));

        assertThat(exception.getMessage()).contains("canceled without a correction");
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
    }

    private Invoice storeOriginalInvoice(final InvoiceStatus status) {
        final HallmarkingOrder order = hallmarkingOrderGenerator.generate();
        when(getHallmarkingOrderPort.getById(order.orderId())).thenReturn(order);
        final List<InvoiceItem> invoiceItems = List.of(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(order.orderId())));
        return storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .office(ControlOffice.BASC)
                .status(status)
                .invoiceItems(invoiceItems)));
    }

    private Invoice rejected(final Invoice invoice) {
        invoice.recordSalesOrderRejected();
        return invoice;
    }

    private Invoice storeCorrectedInvoice(final InvoiceStatus status, final InvoiceCorrectionStatus correctionStatus, final List<InvoiceItem> invoiceItems) {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(
                ControlOffice.BASC, SAP_SALES_ORDER_ID,
                new PositionCorrectionSnapshot(List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), BigDecimal.ZERO))));
        if (correctionStatus == InvoiceCorrectionStatus.REJECTED) {
            correction.recordSalesOrderRejected();
        } else if (correctionStatus == InvoiceCorrectionStatus.SALES_ORDER_CREATED) {
            correction.recordSalesOrderCreated(SAP_CORRECTION_SALES_ORDER_ID);
        }
        return storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .office(ControlOffice.BASC)
                .status(status)
                .correction(correction)
                .invoiceItems(invoiceItems)));
    }

    @Test
    void whenTwoInvoicesWithItemExistForHallmarkingOrderAndApplication_thenSendTwoCommands() {
        final HallmarkingOrder orderOne = hallmarkingOrderGenerator.generate();
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Billing billingHallmarkingOrder = BillingGenerator.generateForHallmarking();
        final List<InvoiceItem> invoiceItemsOne = List.of(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(orderOne.orderId()).billing(billingHallmarkingOrder)));
        final Invoice invoiceOne = storageHelper.store(rejected(Invoice.createNewForOrder(false, BUSINESS_PARTNER_ID, null, ControlOffice.BASC, invoiceItemsOne)));
        final Billing billingApplication = BillingGenerator.generateForAnalysis();
        final List<InvoiceItem> invoiceItemsTwo = List.of(InvoiceItemGenerator.generateForHallmarking(i -> i.billing(billingApplication)));
        final Invoice invoiceTwo = storageHelper.store(rejected(Invoice.createNewForApplication(
                BUSINESS_PARTNER_ID,
                invoiceItemsTwo,
                LocalDate.now().plusDays(APPLICATION_PAYMENT_DUE_DAYS),
                true)));
        when(getHallmarkingOrderPort.getById(orderOne.orderId())).thenReturn(orderOne);

        this.handlerUnderTest.process(List.of(invoiceOne.getId(), invoiceTwo.getId()));

        verify(publishTransactionalEventsPort, times(2)).publishCreateSalesOrderCommand(any(Invoice.class), any(BusinessPartner.class), eq(null), eq(true), eq(false));
    }

    @Test
    void process_whenTwoInvoicesWithItemExistForAnalysisOrders_thenSendTwoCommands() {
        final AnalysisOrder orderOne = analysisOrderGenerator.generate();
        final AnalysisOrder orderTwo = analysisOrderGenerator.generate();
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Billing billingOne = BillingGenerator.generateForAnalysis();
        final List<InvoiceItem> invoiceItemsOne = List.of(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(orderOne.orderId()).billing(billingOne)));
        final Invoice invoiceOne = storageHelper.store(rejected(Invoice.createNewForOrder(false, BUSINESS_PARTNER_ID, null, ControlOffice.BASC,
                                                     invoiceItemsOne)));
        final Billing billingTwo = BillingGenerator.generateForAnalysis();
        final List<InvoiceItem> invoiceItemsTwo = List.of(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(orderTwo.orderId()).billing(billingTwo)));
        final Invoice invoiceTwo = storageHelper.store(rejected(Invoice.createNewForOrder(false, BUSINESS_PARTNER_ID, null, ControlOffice.BASC,
                                                     invoiceItemsTwo)));
        when(getAnalysisOrderPort.getById(orderOne.orderId())).thenReturn(orderOne);
        when(getAnalysisOrderPort.getById(orderTwo.orderId())).thenReturn(orderTwo);

        this.handlerUnderTest.process(List.of(invoiceOne.getId(), invoiceTwo.getId()));

        verify(publishTransactionalEventsPort, times(2)).publishCreateSalesOrderCommand(any(Invoice.class), any(BusinessPartner.class), eq(null), eq(true), eq(false));
    }

    @Test
    void process_whenInvoiceWithoutItem_thenDontSendCommand() {
        final Invoice invoice = Invoice.createNewForOrder(false, BUSINESS_PARTNER_ID, null, ControlOffice.BASC, List.of());
        final Invoice expectedInvoice = this.storageHelper.store(invoice);

        this.handlerUnderTest.process(List.of(expectedInvoice.getId()));

        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), eq(false), eq(false));
    }

    @Test
    void process_whenInvoiceAndItemExistButOrderNot_thenDontSendCommandAndLogError() {
        final UUID randomOrderId = UUID.randomUUID();
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        final Billing billing = BillingGenerator.generateForHallmarking();
        final List<InvoiceItem> invoiceItems = List.of(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(randomOrderId).billing(billing)));
        final Invoice invoice = storageHelper.store(
                Invoice.createNewForOrder(false, BUSINESS_PARTNER_ID, null, ControlOffice.BASC, invoiceItems));

        when(getHallmarkingOrderPort.getById(any())).thenThrow(PreziusNotFoundException.class);

        this.handlerUnderTest.process(List.of(invoice.getId()));

        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), eq(false), eq(false));
        assertThat(listAppender.list)
                .hasSize(2)
                .satisfiesExactly(logEntry -> assertThat(logEntry.getLevel()).isEqualTo(Level.ERROR),
                                  logEntry -> assertThat(logEntry.getLevel()).isEqualTo(Level.ERROR));
    }
}