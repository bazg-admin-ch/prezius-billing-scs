package ch.admin.bazg.prezius.billing.adapter.out.config;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("chartera-mock")
class GetDocumentDeeplinkMock implements GetDocumentDeeplinkPort {

    @Override
    public String getCostsSummaryDocument(final InvoiceItem invoiceItem) {
        return "#";
    }

    @Override
    public String getInvoiceDocumentLink(final String sourceId) {
        return "#";
    }
}
