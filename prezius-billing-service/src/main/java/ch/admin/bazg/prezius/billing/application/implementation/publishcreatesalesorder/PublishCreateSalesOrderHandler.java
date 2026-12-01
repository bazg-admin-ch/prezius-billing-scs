package ch.admin.bazg.prezius.billing.application.implementation.publishcreatesalesorder;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.PublishCreateSalesOrderEventUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
class PublishCreateSalesOrderHandler implements PublishCreateSalesOrderEventUseCase {

    private final GetInvoicePort getInvoicePort;
    private final StoreInvoicePort storeInvoicePort;
    private final GetHallmarkingOrderPort getHallmarkingOrderPort;
    private final GetAnalysisOrderPort getAnalysisOrderPort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;
    private final TransactionTemplate transactionTemplate;

    @Override
    public void process(final List<UUID> invoiceIds) {
        final List<UUID> processedInvoiceIds = new ArrayList<>();
        final Map<UUID, String> failures = new LinkedHashMap<>();
        for (final UUID invoiceId : invoiceIds) {
            try {
                transactionTemplate.executeWithoutResult(status -> resend(invoiceId));
                processedInvoiceIds.add(invoiceId);
            } catch (final RuntimeException e) {
                log.error("Resending PajarCreateSalesOrderCommand for invoice {} failed", invoiceId, e);
                failures.put(invoiceId, e.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            throw new CreateSalesOrderResendFailedException(processedInvoiceIds, failures);
        }
    }

    private void resend(final UUID invoiceId) {
        getInvoicePort.findById(invoiceId).ifPresent(invoice -> {
            if (invoice.isCorrectionOrCanceled()) {
                resendCorrection(invoice);
            } else if (hasItems(invoice) && !billableKindIsOrderButOrderDoesNotExist(invoice)) {
                resendOriginal(invoice);
            }
        });
    }

    private void resendOriginal(final Invoice invoice) {
        invoice.retrySalesOrder();
        storeInvoicePort.store(invoice);
        publishSalesOrderCommandService.publishRetry(invoice);
    }

    private void resendCorrection(final Invoice invoice) {
        invoice.retryCorrectionSalesOrder();
        storeInvoicePort.store(invoice);
        publishSalesOrderCommandService.publishCorrectionRetry(invoice);
    }

    private boolean hasItems(final Invoice invoice) {
        return invoice.getInvoiceItems() != null && !invoice.getInvoiceItems().isEmpty();
    }

    private boolean billableKindIsOrderButOrderDoesNotExist(final Invoice invoice) {
        return invoice.getBillableKind() == BillableKind.ORDER && !existOrders(invoice);
    }

    private boolean existOrders(final Invoice invoice) {
            if (invoice.getInvoiceItems().stream()
                       .map(this::getOrderForInvoiceItem)
                       .filter(Objects::nonNull)
                       .toList().isEmpty()) {
                log.error("InvoicingCreateSalesOrderCommand isn't sent for invoiceBusinessId {}. No orders exist for this invoice.", invoice.getBusinessId());
                return false;
            }
            return true;
    }

    private Object getOrderForInvoiceItem(final InvoiceItem invoiceItem) {
        try {
            final UUID orderId = invoiceItem.getBillableId();
            return switch (invoiceItem.getBilling().getBillingType()) {
                case Billing.BillingType.HALLMARKING_ORDER:
                    yield getHallmarkingOrderPort.getById(orderId);
                case Billing.BillingType.ANALYSIS_ORDER:
                    yield getAnalysisOrderPort.getById(orderId);
                case Billing.BillingType.MANUAL:
                    throw new ApplicationBillingNotYetImplementedException(invoiceItem.getBillableId());
                case Billing.BillingType.APPLICATION:
                    throw new ApplicationBillingNotYetImplementedException(invoiceItem.getBillableId());
                case Billing.BillingType.REGISTRATION:
                    throw new ApplicationBillingNotYetImplementedException(invoiceItem.getBillableId());
            };
        } catch (final PreziusNotFoundException e) {
            log.error("Order {} not found for invoiceItem {}", invoiceItem.getBillableId(), invoiceItem.getId());
            return null;
        }
    }
}