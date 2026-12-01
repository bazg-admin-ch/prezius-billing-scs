package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetInvoiceByIdQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class GetInvoiceByIdHandler implements GetInvoiceByIdQuery {

    private final GetInvoicePort getInvoicePort;
    private final GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;

    @Override
    public Output getById(final UUID id) {

        final var invoice = getInvoicePort.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Invoice with id %s not found".formatted(id)));
        String intermediaryBusinessPartner = null;
        if (invoice.getIntermediaryBusinessPartnerId() != null) {
            intermediaryBusinessPartner = getBusinessPartnersLocalPort.getById(invoice.getIntermediaryBusinessPartnerId()).map(BusinessPartner::getName).orElse(null);
        }
        final InvoiceRecipient recipient = invoice.getRecipient(businessPartnerId -> getBusinessPartnersLocalPort.getById(businessPartnerId)
                .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId)));

        return new Output(invoice.getId(),
                invoice.getBusinessId(),
                recipient.getName(),
                intermediaryBusinessPartner,
                recipient.getId(),
                invoice.getIntermediaryBusinessPartnerId(),
                invoice.getOffice(), invoice.getCreationDate().toLocalDate(),
                invoice.getInvoiceItems()
                        .stream()
                        .map(invoiceItem -> new Output.InvoiceItem(invoiceItem.getId().toString(), invoiceItem.getBillableBusinessId()))
                        .toList());
    }
}
