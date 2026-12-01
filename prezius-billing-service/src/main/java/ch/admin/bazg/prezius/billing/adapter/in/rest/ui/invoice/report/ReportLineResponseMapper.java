package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.report;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase.VatType;

@Component
class ReportLineResponseMapper {

    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String EMPTY_COLUMN = "";
    private static final String DEFAULT_CSV_LANGUAGE = "F";
    private static final Map<String, String> CSV_LANGUAGE_BY_CORRESPONDENCE_LANGUAGE = Map.of(
            "de", "D",
            "fr", "F",
            "it", "I",
            "en", "E");

    /* The CSV has a fixed number of predefined column, so here we are mapping a value to each column. Some columns are empty */
    String toResponseLineString(GenerateInvoiceReportUseCase.InvoiceLineItemOutput lineItem) {
        return getColumnStrings(lineItem).stream()
                .map(column -> column == null ? EMPTY_COLUMN : column)
                .collect(Collectors.joining(";"));
    }

    private List<String> getColumnStrings(final GenerateInvoiceReportUseCase.InvoiceLineItemOutput lineItem) {
        final VatType vatType = lineItem.getLineArticle().getVatType();
        final List<String> columns = new ArrayList<>(Collections.nCopies(160, EMPTY_COLUMN));

        columns.set(0, String.valueOf(lineItem.getInvoiceNumber()));
        columns.set(1, String.valueOf(lineItem.getDocumentType()));
        columns.set(2, lineItem.getCurrentDate().format(dateFormatter));
        columns.set(4, lineItem.getInvoiceBusinessId());
        columns.set(5, lineItem.getTotalCostsWithoutVat().toString());
        columns.set(10, lineItem.getThirdPartyAccountNumber());
        columns.set(12, csvLanguage(lineItem.getBusinessPartnerInfo().executingBusinessPartner()));
        columns.set(13, String.valueOf(lineItem.getDocumentFormat()));
        columns.set(19, lineItem.getBusinessPartnerInfo().encodedAggregatedId());
        columns.set(21, lineItem.getBusinessPartnerInfo().aggregatedName());

        columns.set(24, getStreetPlusNumber(lineItem.getBusinessPartnerInfo().executingBusinessPartner()));
        columns.set(26, lineItem.getBusinessPartnerInfo().executingBusinessPartner().getAddressZipCode());
        columns.set(27, lineItem.getBusinessPartnerInfo().executingBusinessPartner().getAddressCity());
        columns.set(29, lineItem.getBusinessPartnerInfo().executingBusinessPartner().getAddressCountry());
        columns.set(30, csvLanguage(lineItem.getBusinessPartnerInfo().executingBusinessPartner()));
        columns.set(31, lineItem.getBusinessPartnerInfo().executingBusinessPartner().getPhoneNumber());
        columns.set(35, lineItem.getBusinessPartnerInfo().executingBusinessPartner().getEmail());
        columns.set(48, String.valueOf(lineItem.getLineTypeArticle()));
        columns.set(49, lineItem.getLineArticle().getCode());
        columns.set(52, String.valueOf(lineItem.getLineQuantity()));
        columns.set(53, lineItem.getLineItemCosts().toString());
        columns.set(56, lineItem.getLineItemCosts().toString());
        columns.set(59, lineItem.getLineArticle().getTurnoverAccountNumber());
        columns.set(60, vatType.getVatPercentage());
        columns.set(61, String.valueOf(vatType.getCode()));
        columns.set(73, String.valueOf(lineItem.getArticleUpdate()));

        return columns;
    }

    private String getStreetPlusNumber(final InvoiceRecipient recipient) {
        return "%s %s".formatted(recipient.getAddressStreet(), recipient.getAddressNumber());
    }

    private String csvLanguage(final InvoiceRecipient recipient) {
        return Optional.ofNullable(recipient.getCorrespondenceLanguage())
                .map(language -> CSV_LANGUAGE_BY_CORRESPONDENCE_LANGUAGE.get(language.toLowerCase(Locale.ROOT)))
                .orElse(DEFAULT_CSV_LANGUAGE);
    }

}
