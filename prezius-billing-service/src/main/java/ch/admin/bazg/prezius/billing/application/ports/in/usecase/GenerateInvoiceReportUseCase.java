package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.quadrel.filter.QdFilter;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.validation.annotation.Validated;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.LocalDate;

import static ch.admin.bazg.prezius.billing.domain.persisted.Vat.STANDARD_VAT;

@Validated
public interface GenerateInvoiceReportUseCase {

    Flux<InvoiceLineItemOutput> generate(final QdFilter filter, @NotNull final AuthorizationInfo authorizationInfo);

    @Value
    class InvoiceLineItemOutput {
            long invoiceNumber;
            int documentType = 20;
            LocalDate currentDate;
            String invoiceBusinessId;
            BigDecimal totalCostsWithoutVat;
            String thirdPartyAccountNumber = "1100";
            int documentFormat = 1;
            BusinessPartnerInfo businessPartnerInfo;
            int lineTypeArticle = 1;
            LineArticle lineArticle;
            int lineQuantity = 1;
            BigDecimal lineItemCosts;
            String automaticString = "<AUTO>";
            int articleUpdate = 0;
    }

    record BusinessPartnerInfo(InvoiceRecipient executingBusinessPartner, String encodedAggregatedId, String aggregatedName) {}

    @RequiredArgsConstructor
    @Getter
    enum VatType {
        NO_VAT(0, "0"),
        VAT_INCLUDED(1, STANDARD_VAT.stripTrailingZeros().toString()),
        VAT_EXCLUDED(2, STANDARD_VAT.stripTrailingZeros().toString());

        private final int code;
        private final String vatPercentage;
    }

    @RequiredArgsConstructor
    @Getter
    enum LineArticle {
        HALLMARKING("3", VatType.NO_VAT, "3200"),
        PACKING("4", VatType.NO_VAT, "3200"),
        SHIPPING("6", VatType.VAT_INCLUDED, "3200"),
        ANALYSIS("11", VatType.VAT_EXCLUDED, "3300")
        ;

        private final String code;
        private final VatType vatType;
        private final String turnoverAccountNumber;
    }

}
