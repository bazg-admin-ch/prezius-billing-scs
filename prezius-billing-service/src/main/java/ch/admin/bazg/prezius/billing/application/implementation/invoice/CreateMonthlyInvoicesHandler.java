package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateMonthlyInvoicesUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class CreateMonthlyInvoicesHandler implements CreateMonthlyInvoicesUseCase {

    private final GetInvoiceItemPort getInvoiceItemPort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;

    @Retryable(
            retryFor = { Exception.class },
            maxAttempts = 3,
            backoff = @Backoff(delay = 3000)
    )
    @Override
    public void processAll() {
        log.info("Executing CreateMonthlyInvoicesUseCase.processAll()");
        final var cutoffDate = LocalDateTime.now().plusMinutes(1);
        final List<InvoiceItem> foundInvoiceItems = getInvoiceItemPort.getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual(cutoffDate);
        this.createMonthlyInvoicesByItems(foundInvoiceItems, false);
    }

    @Recover
    @SuppressWarnings("unused")
    public void recover(final Exception ex) {
        log.error("Failed to create monthly invoices after multiple retries.", ex);
    }

    @Override
    public void processUntilCutoffDate(final LocalDateTime cutoffDate) {
        final List<InvoiceItem> foundInvoiceItems = getInvoiceItemPort.getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual(cutoffDate);
        this.createMonthlyInvoicesByItems(foundInvoiceItems, true);
    }

    private void createMonthlyInvoicesByItems(final List<InvoiceItem> foundInvoiceItems, final boolean isRetry) {
        log.info("Found {} invoiceItems for invoice creation", foundInvoiceItems.size());

        final List<Invoice> storedInvoices = this.generateAndStoreInvoices(foundInvoiceItems);
        storedInvoices.forEach(invoice -> publishSalesOrderCommandService.publishInvoiceCreation(invoice, isRetry));
        this.generateResultLog(storedInvoices);
    }

    private List<Invoice> generateAndStoreInvoices(final List<InvoiceItem> invoiceItems) {
        final var generatedInvoices = this.generateInvoices(invoiceItems);
        return storeInvoicePort.storeAll(generatedInvoices);
    }

    private List<Invoice> generateInvoices(final List<InvoiceItem> invoiceItems) {
        final Map<InvoiceItemGroupingKey, List<InvoiceItem>> groupedItems
                = invoiceItems.stream()
                              .collect(Collectors.groupingBy(
                                      item -> new InvoiceItemGroupingKey(
                                              item.getBusinessPartnerId(),
                                              item.getIntermediaryBusinessPartnerId(),
                                              item.getOffice())));

        return groupedItems.entrySet()
                .stream()
                .map(this::mapGroupedEntryToInvoice)
                .toList();
    }

    private Invoice mapGroupedEntryToInvoice(final Map.Entry<InvoiceItemGroupingKey, List<InvoiceItem>> entry) {
        final String businessPartnerId = entry.getKey().businessPartnerId();
        final ControlOffice office = entry.getKey().office();
        final String intermediaryBusinessPartnerId = entry.getKey().intermediaryBusinessPartnerId();
        return Invoice.createNewForOrder(
                false,
                businessPartnerId,
                intermediaryBusinessPartnerId,
                office,
                entry.getValue());
    }

    private void generateResultLog(final List<Invoice> invoices) {
        final var orderIds = invoices.stream()
                .flatMap(invoice -> invoice.getInvoiceItems().stream())
                .map(InvoiceItem::getBillableBusinessId)
                .distinct()
                .toList();

        log.info("Created {} monthly invoices for the following orders: {}", invoices.size(), orderIds);
    }

    record InvoiceItemGroupingKey(String businessPartnerId, String intermediaryBusinessPartnerId, ControlOffice office) {}

}
