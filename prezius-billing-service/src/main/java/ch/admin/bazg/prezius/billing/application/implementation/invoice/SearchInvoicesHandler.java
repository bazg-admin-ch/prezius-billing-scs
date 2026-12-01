package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SearchInvoicesUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.service.search.InvoiceSearchService;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.valueobjects.InvoiceDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class SearchInvoicesHandler implements SearchInvoicesUseCase {

    private final InvoiceSearchService invoiceSearchService;
    private final GetDocumentDeeplinkPort getDocumentDeeplinkPort;

    @Override
    public List<OutputItem> search(final Input input) {
        return invoiceSearchService.searchByAuthInfoFilterAndBusinessId(input.authorizationInfo(), input.filter(), input.businessIdSearchString())
                .stream()
                .map(this::toOutputItem)
                .toList();
    }

    private OutputItem toOutputItem(final InvoiceDetails invoiceDetails) {

        final var invoiceDocumentDeeplink = getInvoiceDocumentDeeplink(invoiceDetails.invoice());
        return new OutputItem(invoiceDetails, invoiceDocumentDeeplink);
    }

    private String getInvoiceDocumentDeeplink(final Invoice invoice) {
        return StringUtils.hasText(invoice.getExternalInvoiceDocumentId())
                ? getDocumentDeeplinkPort.getInvoiceDocumentLink(invoice.getExternalInvoiceDocumentId())
                : null;
    }

}
