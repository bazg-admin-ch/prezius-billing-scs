package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PublishSalesOrderCommandService {

    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;

    public void publishInvoiceCreation(final Invoice storedInvoice) {
        publishInvoiceCreation(storedInvoice, false);
    }

    public void publishInvoiceCreation(final Invoice storedInvoice, final boolean isRetry) {
        final CommandParties parties = resolveBusinessPartners(storedInvoice);
        publishTransactionalEventsPort.publishInvoiceCreatedEvent(storedInvoice);
        publishCommand(storedInvoice, parties, isRetry, false);
    }

    public void publishRetry(final Invoice storedInvoice) {
        publishCommand(storedInvoice, resolveBusinessPartners(storedInvoice), true, false);
    }

    public void publishCorrection(final Invoice storedInvoice) {
        publishCommand(storedInvoice, resolveBusinessPartners(storedInvoice), false, true);
    }

    public void publishCorrectionRetry(final Invoice storedInvoice) {
        publishCommand(storedInvoice, resolveBusinessPartners(storedInvoice), true, true);
    }

    private CommandParties resolveBusinessPartners(final Invoice storedInvoice) {
        final InvoiceRecipient recipient = storedInvoice.getRecipient(this::getBusinessPartner);

        final BusinessPartner intermediaryBusinessPartner = storedInvoice.getIntermediaryBusinessPartnerId() == null ? null :
                getBusinessPartner(storedInvoice.getIntermediaryBusinessPartnerId());

        return new CommandParties(recipient, intermediaryBusinessPartner);
    }

    private void publishCommand(final Invoice storedInvoice, final CommandParties parties, final boolean isRetry, final boolean correction) {
        if (storedInvoice.getOffice().getTenant() == Tenant.BAZG) {
            publishTransactionalEventsPort.publishCreateSalesOrderCommand(storedInvoice, parties.recipient(), parties.intermediaryBusinessPartner(), isRetry, correction);
        }
    }

    private BusinessPartner getBusinessPartner(final String businessPartnerId) {
        return getBusinessPartnersLocalPort.getById(businessPartnerId)
                .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId));
    }

    private record CommandParties(InvoiceRecipient recipient, BusinessPartner intermediaryBusinessPartner) {}
}
