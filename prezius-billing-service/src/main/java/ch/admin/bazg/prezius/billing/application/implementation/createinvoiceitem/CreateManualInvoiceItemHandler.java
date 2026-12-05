package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateManualInvoiceItemUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.domainservice.manualbilling.ManualBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.config.FeatureFlags.DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class CreateManualInvoiceItemHandler implements CreateManualInvoiceItemUseCase {

    private final StoreInvoiceItemPort storeInvoiceItemPort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;
    private final GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;

    @Override
    public void process(final Input input) {
        validateExternalRecipientSupported(input);
        final InvoiceRecipient recipient = input.externalRecipient() != null ? toExternalRecipient(input.externalRecipient()) : getBusinessPartner(input.businessPartnerId());

        final InvoiceItem storedInvoiceItem = createInvoiceItem(input, recipient);
        final Invoice storedInvoice = createManualInvoice(storedInvoiceItem, input, recipient);
        publishTransactionalEventsPort.publishBillingCreatedEvent(storedInvoiceItem.getBilling());
        publishSalesOrderCommandService.publishInvoiceCreation(storedInvoice);

        log.info("CreateManualInvoiceItemUseCase: Created invoiceItem {} with invoice {} for manual billing {}",
                storedInvoiceItem.getId(), storedInvoice.getId(), input.billableBusinessId());
    }

    private void validateExternalRecipientSupported(final Input input) {
        if (input.externalRecipient() != null && input.controlOffice().getTenant() == Tenant.BAZG
                && !DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION.isActive()) {
            throw new ExternalInvoiceRecipientNotEnabledException();
        }
    }

    private BusinessPartner getBusinessPartner(final String businessPartnerId) {
        return getBusinessPartnersLocalPort.getById(businessPartnerId)
                .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId));
    }

    private static ExternalInvoiceRecipient toExternalRecipient(final Input.ExternalRecipient externalRecipient) {
        return ExternalInvoiceRecipient.createNew(
                externalRecipient.name(),
                externalRecipient.addressStreet(),
                externalRecipient.addressStreetNumber(),
                externalRecipient.city(),
                externalRecipient.zipCode(),
                externalRecipient.countryCode(),
                externalRecipient.correspondenceLanguage());
    }

    private InvoiceItem createInvoiceItem(final Input input, final InvoiceRecipient recipient) {
        final List<ManualBillingPosition> manualBillingPositions = input.positions().stream()
                .map(p -> ManualBillingCalculationService.calculate(p.feeRubric(), p.costNoVat(), recipient))
                .toList();
        final ManualBilling manualBilling = ManualBillingCalculationService.calculate(manualBillingPositions);
        final InvoiceItem storedInvoiceItem = storeInvoiceItemPort.store(InvoiceItem.createNew(
                input.billableBusinessId(),
                UUID.randomUUID(),
                manualBilling,
                input.controlOffice(),
                recipient.getId(),
                null));
        return storedInvoiceItem;
    }

    private Invoice createManualInvoice(final InvoiceItem invoiceItem, final Input input, final InvoiceRecipient recipient) {
        final Invoice newInvoice = Invoice.createNewForManual(recipient, List.of(invoiceItem), input.controlOffice());
        return storeInvoicePort.store(newInvoice);
    }
}
