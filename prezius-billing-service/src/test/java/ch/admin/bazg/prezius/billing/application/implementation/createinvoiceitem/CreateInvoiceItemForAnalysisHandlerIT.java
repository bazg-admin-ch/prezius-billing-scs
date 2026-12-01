package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.service.GenerateAnalysisPositionInfoService;
import ch.admin.bazg.prezius.billing.application.service.GenerateHallmarkingPositionInfoService;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CreateInvoiceItemForAnalysisHandlerIT extends ITBase {

    @MockitoBean
    private final GetAnalysisOrderPort getAnalysisOrderPort;
    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    @MockitoBean
    private final GenerateAnalysisPositionInfoService generateAnalysisPositionInfoService;
    @MockitoBean
    private final GenerateHallmarkingPositionInfoService ignore;

    private final CreateInvoiceItemForOrderHandler handlerUnderTest;

    @Test
    void whenOrderInvoicingIsMonthly_thenCreateInvoiceItemWithoutInvoice() {
        final var orderId = UUID.randomUUID();
        final var bpId = "id";
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.id(bpId));
        final var position1 = analysisPositionGenerator.generate();
        final var position2 = analysisPositionGenerator.generate();
        final var order = analysisOrderGenerator.generate(o -> o
                .id(orderId)
                .positions(List.of(position1, position2))
                .analysisType(AnalysisType.CONFORMITY_EVALUATION_COATING)
                .au(true)
                .businessPartnerId(bpId)
                .invoicing(Invoicing.CLIENT_ACCOUNT));
        storageHelper.store(businessPartner);
        final var storedAnalysisFee = storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));
        final var analysisPositionInfo1 = AnalysisPositionInfo.createWithoutOverridePrice(position1, BigDecimal.valueOf(3.25));
        final var analysisPositionInfo2 = new AnalysisPositionInfo(position2, BigDecimal.valueOf(2.25), BigDecimal.valueOf(10));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(order);
        when(generateAnalysisPositionInfoService.generate(eq(order), any())).thenReturn(List.of(analysisPositionInfo1, analysisPositionInfo2));

        handlerUnderTest.process(OrderType.ANALYSIS, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.ANALYSIS_ORDER)).orElseThrow();
        assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(485.10));
        assertThat(foundInvoiceItem.getInvoice()).isNull();
        assertThat(invoiceRepository.count()).isZero();
        final var generateAnalysisPositionInfoServiceFeeArgument = ArgumentCaptor.forClass(AnalysisFee.class);
        verify(generateAnalysisPositionInfoService).generate(any(), generateAnalysisPositionInfoServiceFeeArgument.capture());
        assertThat(generateAnalysisPositionInfoServiceFeeArgument.getValue().getId()).isEqualTo(storedAnalysisFee.getId());
        final ArgumentCaptor<Billing> billingCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingCaptor.capture());
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
        assertThat(billingCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());
    }

    @Test
    void whenAnalysisTypeIsSamplesFromHallmarking_thenDoNotCreateInvoiceItemAndPublishInvoicingNotRequiredEvent() {
        final var orderId = UUID.randomUUID();
        final var bpId = "4665";
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.id(bpId));
        storageHelper.store(businessPartner);
        final var order = analysisOrderGenerator.generate(o -> o
                .id(orderId)
                .analysisType(AnalysisType.SAMPLES_FROM_HALLMARKING)
                .businessPartnerId(bpId));
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(order);

        handlerUnderTest.process(OrderType.ANALYSIS, orderId);

        assertThat(invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.ANALYSIS_ORDER))).isEmpty();
        assertThat(invoiceRepository.count()).isZero();
        verify(publishTransactionalEventsPort).publishInvoicingNotRequiredEvent(order);
        verify(publishTransactionalEventsPort, never()).publishBillingCreatedEvent(any());
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void whenOrderInvoicingIsSingleAndBazgOffice_thenCreateInvoiceItemWithInvoiceAndPublishCreateSalesOrderCommand() {
        final var orderId = UUID.randomUUID();
        final var bpId = "bpId";
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.id(bpId));
        final var order = analysisOrderGenerator.generate(o -> o
                        .id(orderId)
                        .controlOffice(ControlOffice.BASC)
                        .businessPartnerId(bpId)
                        .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                        .au(true)
                        .invoicing(Invoicing.SINGLE_BILL));
        storageHelper.store(businessPartner);
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));
        final var analysisPositionInfo = AnalysisPositionInfo.createWithoutOverridePrice(order.positions().getFirst(), BigDecimal.ZERO);
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(order);
        when(generateAnalysisPositionInfoService.generate(eq(order), any())).thenReturn(List.of(analysisPositionInfo));

        handlerUnderTest.process(OrderType.ANALYSIS, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.ANALYSIS_ORDER)).orElseThrow();
        assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(86.48)); // value of one position with only metal based fee, no hours or overridePrice
        assertThat(foundInvoiceItem.getInvoice()).isNotNull();
        final var foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        this.assertInvoice(foundInvoice, order);

        final ArgumentCaptor<BusinessPartner> businessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<BusinessPartner> intermediaryBusinessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        final ArgumentCaptor<Billing> billingCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(invoiceCaptor.capture(), businessPartnerCaptor.capture(), intermediaryBusinessPartnerCaptor.capture(), eq(false), eq(false));
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingCaptor.capture());
        assertThat(businessPartnerCaptor.getValue().getId()).isEqualTo(foundInvoice.getBusinessPartnerId());
        assertThat(intermediaryBusinessPartnerCaptor.getValue()).isNull();
        assertThat(invoiceCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
        assertThat(billingCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());
    }

    @Test
    void whenOrderInvoicingIsSingleAndBazgOfficeAndIntermediaryBpIsSet_thenCreateInvoiceItemWithInvoiceAndPublishCreateSalesOrderCommandWithIntermediaryBp() {
        final var orderId = UUID.randomUUID();
        final var bpId = "id_1";
        final var iBpId = "bpId_2";
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.id(bpId));
        final var intermediaryBusinessPartner = businessPartnerGenerator.generate(bp -> bp.id(iBpId));
        final var order = analysisOrderGenerator.generate(o -> o
                .id(orderId)
                .controlOffice(ControlOffice.BASC)
                .businessPartnerId(bpId)
                .intermediaryBusinessPartnerId(iBpId)
                .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                .au(true)
                .invoicing(Invoicing.SINGLE_BILL));
        storageHelper.store(businessPartner);
        storageHelper.store(intermediaryBusinessPartner);
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));
        final var analysisPositionInfo = AnalysisPositionInfo.createWithoutOverridePrice(order.positions().getFirst(), BigDecimal.valueOf(1));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(order);
        when(generateAnalysisPositionInfoService.generate(eq(order), any())).thenReturn(List.of(analysisPositionInfo));

        handlerUnderTest.process(OrderType.ANALYSIS, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.ANALYSIS_ORDER)).orElseThrow();
        assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(232.42)); // price of one position with metal based costs and one hour of analysis
        assertThat(foundInvoiceItem.getInvoice()).isNotNull();
        final var foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        this.assertInvoice(foundInvoice, order);

        final ArgumentCaptor<BusinessPartner> businessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<BusinessPartner> intermediaryBusinessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        final ArgumentCaptor<Billing> billingCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(invoiceCaptor.capture(), businessPartnerCaptor.capture(), intermediaryBusinessPartnerCaptor.capture(), eq(false), eq(false));
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingCaptor.capture());
        assertThat(businessPartnerCaptor.getValue().getId()).isEqualTo(foundInvoice.getBusinessPartnerId());
        assertThat(intermediaryBusinessPartnerCaptor.getValue().getId()).isEqualTo(foundInvoice.getIntermediaryBusinessPartnerId());
        assertThat(invoiceCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
        assertThat(billingCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());
    }

    @Test
    void whenOrderInvoicingIsSingleAndNeOffice_thenCreateInvoiceItemWithInvoiceAndDoNotPublishCreateSalesOrderCommand() {
        final var orderId = UUID.randomUUID();
        final var bpId = "iid";
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.id(bpId));
        final var order = analysisOrderGenerator.generate(o -> o
                .id(orderId)
                .controlOffice(ControlOffice.CDFC)
                .businessPartnerId(bpId)
                .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                .au(true)
                .invoicing(Invoicing.SINGLE_BILL));
        storageHelper.store(businessPartner);
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));
        final var analysisPositionInfo = AnalysisPositionInfo.createWithoutOverridePrice(order.positions().getFirst(), BigDecimal.ZERO);
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(order);
        when(generateAnalysisPositionInfoService.generate(eq(order), any())).thenReturn(List.of(analysisPositionInfo));

        handlerUnderTest.process(OrderType.ANALYSIS, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.ANALYSIS_ORDER)).orElseThrow();
        assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(86.48));
        assertThat(foundInvoiceItem.getInvoice()).isNotNull();
        final var foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        this.assertInvoice(foundInvoice, order);

        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        final ArgumentCaptor<Billing> billingCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingCaptor.capture());
        assertThat(invoiceCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
        assertThat(billingCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());
    }

    @Test
    void whenFeeDoesNotExist_thenThrowNotFoundException() {
        final var orderId = UUID.randomUUID();
        final var order = analysisOrderGenerator.generate(o -> o
                .id(orderId)
                .intermediaryBusinessPartnerId("iid"));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(order);

        assertThrows(FeeNotFoundException.class, () -> handlerUnderTest.process(OrderType.ANALYSIS, orderId));
    }

    private void assertInvoice(final Invoice invoice, final AnalysisOrder order) {
        assertThat(invoice.getBusinessId()).isNotNull();
        assertThat(invoice.getOffice()).isEqualTo(order.controlOffice());
        assertThat(invoice.getBusinessPartnerId()).isEqualTo(order.businessPartnerId());
        assertThat(invoice.getIntermediaryBusinessPartnerId()).isEqualTo(order.intermediaryBusinessPartnerId());
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
    }

    private void assertInvoiceItem(final InvoiceItem foundInvoiceItem, final AnalysisOrder analysisOrder, final BigDecimal expectedCostWithVat) {
        assertThat(foundInvoiceItem.getBillableId()).isEqualTo(analysisOrder.id());
        assertThat(foundInvoiceItem.getBillableBusinessId()).isEqualTo(analysisOrder.orderBusinessId());
        assertThat(foundInvoiceItem.getOffice()).isEqualTo(analysisOrder.controlOffice());
        assertThat(foundInvoiceItem.getBusinessPartnerId()).isEqualTo(analysisOrder.businessPartnerId());
        assertThat(foundInvoiceItem.getIntermediaryBusinessPartnerId()).isEqualTo(analysisOrder.intermediaryBusinessPartnerId());
        assertThat(foundInvoiceItem.getBilling()).isNotNull();
        assertThat(foundInvoiceItem.getBilling()).isInstanceOf(AnalysisBilling.class);
        assertThat(foundInvoiceItem.getBilling().getTotalCostWithVat()).isEqualByComparingTo(expectedCostWithVat);
        assertThat(foundInvoiceItem.getBilling().getBillingType()).isEqualTo(Billing.BillingType.ANALYSIS_ORDER);
    }
}
