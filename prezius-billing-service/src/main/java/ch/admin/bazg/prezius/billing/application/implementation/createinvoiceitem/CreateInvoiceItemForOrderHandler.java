package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForOrderUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.order.Order;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType.SAMPLES_FROM_HALLMARKING;
import static ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType.SAMPLES_FROM_OTHER_PROCESSES;

@Component
@RequiredArgsConstructor
@Slf4j
class CreateInvoiceItemForOrderHandler implements CreateInvoiceItemForOrderUseCase {

    private final GenerateBillingService generateBillingService;
    private final GetHallmarkingOrderPort getHallmarkingOrderPort;
    private final GetAnalysisOrderPort getAnalysisOrderPort;
    private final StoreInvoiceItemPort storeInvoiceItemPort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;

    @Override
    @Transactional
    public void process(final OrderType orderType, final UUID orderId) {
        final var orderInfo = getOrderInfo(orderType, orderId);
        if (orderInfo.billingRequired()) {
            this.createInvoiceItem(orderInfo.order());
        } else {
            this.publishBillingNotRequiredEvent(orderInfo.order());
        }

    }

    private OrderInfo getOrderInfo(final OrderType orderType, final UUID orderId) {
        if (orderType == OrderType.HALLMARKING) {
            final HallmarkingOrder hallmarkingOrder = getHallmarkingOrderPort.getById(orderId);
            return new OrderInfo(hallmarkingOrder, true);
        } else {
            final AnalysisOrder analysisOrder = getAnalysisOrderPort.getById(orderId);
            final boolean billingRequired = !List.of(SAMPLES_FROM_HALLMARKING, SAMPLES_FROM_OTHER_PROCESSES)
                                                 .contains(analysisOrder.analysisType());
            return new OrderInfo(analysisOrder, billingRequired);
        }
    }

    private void publishBillingNotRequiredEvent(final Order order) {
        publishTransactionalEventsPort.publishInvoicingNotRequiredEvent(order);
        log.info("No invoiceItem created because billing is not required for order {})", order.orderBusinessId());
    }

    private void createInvoiceItem(final Order order) {
        final var billing = generateBillingService.generate(order);
        final InvoiceItem newInvoiceItem = InvoiceItem.createNew(
                order.orderBusinessId(),
                order.orderId(),
                billing,
                order.controlOffice(),
                order.businessPartnerId(),
                order.intermediaryBusinessPartnerId());

        final InvoiceItem storedInvoiceItem = storeInvoiceItemPort.store(newInvoiceItem);

        if (order.invoicing() == Invoicing.SINGLE_BILL) {
            final var storedInvoice = this.createSingleInvoice(storedInvoiceItem);
            log.info("Created invoiceItem with single invoice {} for order {} (invoicing = {})",
                     storedInvoice.getBusinessId(), order.orderBusinessId(), order.invoicing());
        } else {
            log.info("Created invoiceItem without invoice for order {} (invoicing = {})",
                     order.orderBusinessId(), order.invoicing());
        }

        publishTransactionalEventsPort.publishBillingCreatedEvent(billing);
    }

    private Invoice createSingleInvoice(final InvoiceItem invoiceItem) {

        final Invoice newInvoice = Invoice.createNewForOrder(
                true,
                invoiceItem.getBusinessPartnerId(), invoiceItem.getIntermediaryBusinessPartnerId(),
                invoiceItem.getOffice(), List.of(invoiceItem));
        final Invoice storedInvoice = storeInvoicePort.store(newInvoice);

        this.publishSalesOrderCommandService.publishInvoiceCreation(storedInvoice);
        return storedInvoice;
    }

    record OrderInfo(Order order, boolean billingRequired) {}
}
