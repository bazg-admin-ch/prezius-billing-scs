package ch.admin.bazg.prezius.billing.adapter.out.config;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@Profile("!chartera-mock")
@RequiredArgsConstructor
class CharteraOutputDeeplinkConfigAdapter implements GetDocumentDeeplinkPort {

    private final CharteraOutputRestProperties charteraOutputRestProperties;

    @Override
    public String getCostsSummaryDocument(final InvoiceItem invoiceItem) {
        final String docTypeId = isInvoiceItemFromNeOffice(invoiceItem.getOffice())
                ? DocumentType.COST_SUMMARY.getNeCode()
                : DocumentType.COST_SUMMARY.getBazgCode();

        final UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(charteraOutputRestProperties.uiBaseUrl())
                .pathSegment("output", "deeplink", "documents")
                .queryParam("sourceId", invoiceItem.getBillableBusinessId())
                .queryParam("docTypeId", docTypeId);
        return builder.toUriString();
    }

    @Override
    public String getInvoiceDocumentLink(final String sourceId) {
        final UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(charteraOutputRestProperties.uiBaseUrl())
                .pathSegment("output", "deeplink", "documents")
                .queryParam("sourceId", sourceId);
        return builder.toUriString();
    }

    private boolean isInvoiceItemFromNeOffice(final ControlOffice office) {
        return office.getTenant().equals(Tenant.NE);
    }
}
