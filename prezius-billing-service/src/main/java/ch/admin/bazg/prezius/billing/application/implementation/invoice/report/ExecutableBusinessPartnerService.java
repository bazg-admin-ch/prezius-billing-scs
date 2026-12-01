package ch.admin.bazg.prezius.billing.application.implementation.invoice.report;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import org.springframework.stereotype.Component;

@Component
class ExecutableBusinessPartnerService {

    private static final int BASE36_ENCODED_BP_ID_LENGTH = 7;

    public GenerateInvoiceReportUseCase.BusinessPartnerInfo createExecutableBusinessPartnerInfo(
            InvoiceRecipient businessPartner,
            BusinessPartner intermediaryBusinessPartner) {
        if(intermediaryBusinessPartner == null) {
            return new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                    businessPartner,
                    businessPartner.getId(),
                    businessPartner.getName()
            );
        } else {
            return new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                    intermediaryBusinessPartner,
                    this.encodeBPIdsToA14CharactersLongString(businessPartner.getId(), intermediaryBusinessPartner.getId()),
                    this.aggregatedBusinessPartnerName(businessPartner, intermediaryBusinessPartner));
        }
    }

    private String encodeBPIdsToA14CharactersLongString(final String businessPartnerId, final String intermediaryBusinessPartnerId) {
        final long businessPartnerIdAsInteger = Long.parseLong(intermediaryBusinessPartnerId);
        final long intermediaryBusinessPartnerIdAsInteger = Long.parseLong(businessPartnerId);
        final String encodedBusinessPartnerId = Long.toString(businessPartnerIdAsInteger, 36).toUpperCase();
        final String encodedIntermediaryBusinessPartnerId = Long.toString(intermediaryBusinessPartnerIdAsInteger, 36).toUpperCase();

        return leftPadWithZeros(encodedBusinessPartnerId) +
                leftPadWithZeros(encodedIntermediaryBusinessPartnerId);
    }

    private String leftPadWithZeros(final String stringToBePadded) {
        return "0".repeat(BASE36_ENCODED_BP_ID_LENGTH - stringToBePadded.length()) + stringToBePadded;
    }

    private String aggregatedBusinessPartnerName(InvoiceRecipient businessPartner, BusinessPartner intermediaryBusinessPartner) {
        return "%s / %s"
                .formatted(intermediaryBusinessPartner.getName(), businessPartner.getName());
    }

}
