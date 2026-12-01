package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForRegistrationUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetRegistrationPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.domainservice.registrationbilling.RegistrationBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class CreateInvoiceItemForRegistrationHandler implements CreateInvoiceItemForRegistrationUseCase {

    private static final int REGISTRATION_SURVEILLANCE_PAYMENT_DUE_DAYS = 30;

    private final GetRegistrationPort getRegistrationPort;
    private final StoreInvoiceItemPort storeInvoiceItemPort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;

    @Override
    public void process(final Input input) {
        final var registration = getRegistrationPort.getById(input.registrationId());

        if (isMeltersLicenceSurveillanceCoveredByAssayerLicence(input)) {
            log.info("Skipping surveillance billing for registration {} (MELTERS_LICENCE): business partner {} already holds an ASSAYER_LICENCE",
                     input.registrationId(), input.businessPartnerId());
            return;
        }

        final InvoiceItem newInvoiceItem = createInvoiceItem(input, registration);
        final Invoice newInvoice = createSingleInvoiceAndPublishCommand(newInvoiceItem);
        publishTransactionalEventsPort.publishBillingCreatedEvent(newInvoiceItem.getBilling());

        log.info("Created invoiceItem {} with invoice {} for registration {} ({})",
                 newInvoiceItem.getId(), newInvoice.getId(), input.registrationId(), input.registrationDetailType());
    }

    private boolean isMeltersLicenceSurveillanceCoveredByAssayerLicence(final Input input) {
        return input.registrationDetailType() == LicenceType.MELTERS_LICENCE
                && input.businessPartnerRegistrationsReferences().stream()
                        .anyMatch(reference -> reference.registrationDetailType() == LicenceType.ASSAYER_LICENCE);
    }

    private InvoiceItem createInvoiceItem(final Input input, final GetRegistrationPort.Output registration) {
        final RegistrationBilling billing = RegistrationBillingCalculationService.calculate(input.registrationDetailType(), registration.registeredOn());

        return storeInvoiceItemPort.store(InvoiceItem.createNew(
                input.registrationBusinessId(),
                input.registrationId(),
                billing,
                ControlOffice.BAZG,
                input.businessPartnerId(),
                null));
    }

    private Invoice createSingleInvoiceAndPublishCommand(final InvoiceItem invoiceItem) {
        final Invoice newInvoice = createInvoice(invoiceItem);
        final Invoice storedInvoice = storeInvoicePort.store(newInvoice);

        this.publishSalesOrderCommandService.publishInvoiceCreation(storedInvoice);
        return storedInvoice;
    }

    private Invoice createInvoice(final InvoiceItem invoiceItem) {
        return Invoice.createNewForRegistration(
                invoiceItem.getBusinessPartnerId(),
                List.of(invoiceItem),
                REGISTRATION_SURVEILLANCE_PAYMENT_DUE_DAYS);
    }
}
