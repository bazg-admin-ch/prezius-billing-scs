package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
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
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPositionInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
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
class CreateInvoiceItemForHallmarkingHandlerIT extends ITBase {

    @MockitoBean
    private final GetHallmarkingOrderPort getHallmarkingOrderPort;
    @MockitoBean
    private final GetAnalysisOrderPort ignoreAnalysisOrderPort;
    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    @MockitoBean
    private final GenerateHallmarkingPositionInfoService generateHallmarkingPositionInfoService;
    @MockitoBean
    private final GenerateAnalysisPositionInfoService ignore;

    private final CreateInvoiceItemForOrderHandler handlerUnderTest;

    @Test
    void whenOrderInvoicingIsMonthly_thenCreateInvoiceItemWithoutInvoice() {
        final var orderId = UUID.randomUUID();
        final var businessPartnerId = "bpId";
        final var order = hallmarkingOrderGenerator.generate(o -> o
                .orderId(orderId)
                .businessPartnerId(businessPartnerId)
                .invoicing(Invoicing.CLIENT_ACCOUNT));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final var hallmarkingPositionInfo = new HallmarkingPositionInfo(order.positions().getFirst(), 0, 0, List.of());
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);
        when(generateHallmarkingPositionInfoService.generate(order)).thenReturn(List.of(hallmarkingPositionInfo));

        handlerUnderTest.process(OrderType.HALLMARKING, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.HALLMARKING_ORDER)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(2.00), false);
        assertThat(invoiceRepository.count()).isZero();
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void whenOrderInvoicingIsSingleAndBazgOffice_thenCreateInvoiceItemWithInvoiceAndPublishCreateSalesOrderCommand() {
        final var orderId = UUID.randomUUID();
        final var bpId = "bpId";
        final var order = hallmarkingOrderGenerator.generate(o -> o
                        .orderId(orderId)
                        .controlOffice(ControlOffice.BASC)
                        .businessPartnerId(bpId)
                        .invoicing(Invoicing.SINGLE_BILL));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(bpId)));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final List<HallmarkingPositionInfo> hallmarkingPositionInfoList = List.of();
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);
        when(generateHallmarkingPositionInfoService.generate(order)).thenReturn(hallmarkingPositionInfoList);

        handlerUnderTest.process(OrderType.HALLMARKING, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.HALLMARKING_ORDER)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(2.00), true);
        final var foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        this.assertInvoice(foundInvoice, order);

        final ArgumentCaptor<BusinessPartner> businessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<BusinessPartner> intermediaryBusinessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(invoiceCaptor.capture(), businessPartnerCaptor.capture(), intermediaryBusinessPartnerCaptor.capture(), eq(false), eq(false));
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
        assertThat(businessPartnerCaptor.getValue().getId()).isEqualTo(foundInvoice.getBusinessPartnerId());
        assertThat(intermediaryBusinessPartnerCaptor.getValue()).isNull();
        assertThat(invoiceCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
    }

    @Test
    void whenOrderInvoicingIsSingleAndBazgOfficeAndIntermediaryBpIsSet_thenCreateInvoiceItemWithInvoiceAndPublishCreateSalesOrderCommandWithIntermediaryBp() {
        final var orderId = UUID.randomUUID();
        final var iBpId = "bpId_2";
        final var bpId = "id_1";
        final var order = hallmarkingOrderGenerator.generate(o -> o
                .orderId(orderId)
                .controlOffice(ControlOffice.BASC)
                .businessPartnerId(bpId)
                .intermediaryBusinessPartnerId(iBpId)
                .invoicing(Invoicing.SINGLE_BILL));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(bpId)));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(iBpId)));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final List<HallmarkingPositionInfo> hallmarkingPositionInfoList = List.of();
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);
        when(generateHallmarkingPositionInfoService.generate(order)).thenReturn(hallmarkingPositionInfoList);

        handlerUnderTest.process(OrderType.HALLMARKING, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.HALLMARKING_ORDER)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(2.00), true);
        final var foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        this.assertInvoice(foundInvoice, order);

        final ArgumentCaptor<BusinessPartner> businessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<BusinessPartner> intermediaryBusinessPartnerCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(invoiceCaptor.capture(), businessPartnerCaptor.capture(), intermediaryBusinessPartnerCaptor.capture(), eq(false), eq(false));
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
        assertThat(businessPartnerCaptor.getValue().getId()).isEqualTo(foundInvoice.getBusinessPartnerId());
        assertThat(intermediaryBusinessPartnerCaptor.getValue().getId()).isEqualTo(foundInvoice.getIntermediaryBusinessPartnerId());
        assertThat(invoiceCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
    }

    @Test
    void whenOrderInvoicingIsSingleAndNeOffice_thenCreateInvoiceItemWithInvoiceAndDoNotPublishCreateSalesOrderCommand() {
        final var orderId = UUID.randomUUID();
        final var businessPartnerId = "BP_02";
        final var order = hallmarkingOrderGenerator.generate(o -> o
                .orderId(orderId)
                .controlOffice(ControlOffice.CDFC)
                .businessPartnerId(businessPartnerId)
                .invoicing(Invoicing.SINGLE_BILL));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final List<HallmarkingPositionInfo> hallmarkingPositionInfoList = List.of();
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);
        when(generateHallmarkingPositionInfoService.generate(order)).thenReturn(hallmarkingPositionInfoList);

        handlerUnderTest.process(OrderType.HALLMARKING, orderId);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(orderId, List.of(Billing.BillingType.HALLMARKING_ORDER)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, order, BigDecimal.valueOf(2.00), true);
        final var foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        this.assertInvoice(foundInvoice, order);

        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
    }

    @Test
    void whenFeeDoesNotExist_thenThrowNotFoundException() {
        final var orderId = UUID.randomUUID();
        final var order = hallmarkingOrderGenerator.generate(o -> o
                .orderId(orderId)
                .intermediaryBusinessPartnerId("iid"));
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);

        assertThrows(FeeNotFoundException.class, () -> handlerUnderTest.process(OrderType.HALLMARKING, orderId));
    }

    private void assertInvoice(final Invoice invoice, final HallmarkingOrder order) {
        assertThat(invoice.getBusinessId()).isNotNull();
        assertThat(invoice.getOffice()).isEqualTo(order.controlOffice());
        assertThat(invoice.getBusinessPartnerId()).isEqualTo(order.businessPartnerId());
        assertThat(invoice.getIntermediaryBusinessPartnerId()).isEqualTo(order.intermediaryBusinessPartnerId());
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
    }

    private void assertInvoiceItem(
            final InvoiceItem foundInvoiceItem,
            final HallmarkingOrder analysisOrder,
            final BigDecimal expectedCostWithVat,
            final boolean containsInvoice) {
        assertThat(foundInvoiceItem.getBillableId()).isEqualTo(analysisOrder.orderId());
        assertThat(foundInvoiceItem.getBillableBusinessId()).isEqualTo(analysisOrder.orderBusinessId());
        assertThat(foundInvoiceItem.getOffice()).isEqualTo(analysisOrder.controlOffice());
        assertThat(foundInvoiceItem.getBusinessPartnerId()).isEqualTo(analysisOrder.businessPartnerId());
        assertThat(foundInvoiceItem.getIntermediaryBusinessPartnerId()).isEqualTo(analysisOrder.intermediaryBusinessPartnerId());
        assertThat(foundInvoiceItem.getBilling()).isNotNull();
        assertThat(foundInvoiceItem.getBilling()).isInstanceOf(HallmarkingBilling.class);
        assertThat(foundInvoiceItem.getBilling().getTotalCostWithVat()).isEqualByComparingTo(expectedCostWithVat);
        assertThat(foundInvoiceItem.getBilling().getBillingType()).isEqualTo(Billing.BillingType.HALLMARKING_ORDER);
        if (containsInvoice) {
            assertThat(foundInvoiceItem.getInvoice()).isNotNull();
        } else {
            assertThat(foundInvoiceItem.getInvoice()).isNull();
        }
    }
}