package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.valueobjects.InvoiceDetails;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.quadrel.filter.QdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface SearchInvoicesUseCase {

    List<OutputItem> search(@NotNull @Valid Input input);

    @Builder
    record Input(@NotNull AuthorizationInfo authorizationInfo,
                 QdFilter filter,
                 String businessIdSearchString) {}

    record OutputItem(InvoiceDetails invoiceDetails, String invoiceDocumentDeeplink) {
        public static OutputItem of(Invoice invoice, InvoiceRecipient invoiceRecipient, BusinessPartner intermediaryBusinessPartner, String invoiceDocumentDeeplink) {
            return new OutputItem(new InvoiceDetails(invoice, invoiceRecipient, intermediaryBusinessPartner), invoiceDocumentDeeplink);
        }
    }
}
