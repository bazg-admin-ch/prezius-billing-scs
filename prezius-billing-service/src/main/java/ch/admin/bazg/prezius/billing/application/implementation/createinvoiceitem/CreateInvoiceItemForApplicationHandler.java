package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForApplicationUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.domainservice.applicationbilling.ApplicationBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class CreateInvoiceItemForApplicationHandler implements CreateInvoiceItemForApplicationUseCase {

    private static final int APPLICATION_PAYMENT_DUE_DAYS = 90;
    private static final int SHORT_PAYMENT_DUE_DAYS = 30;

    private final StoreInvoiceItemPort storeInvoiceItemPort;
    private final StoreInvoicePort storeInvoicePort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;

    @Override
    public void process(final Input input) {
        if (input.applicationType() == ApplicationType.DELETION) {
            log.info("Skipping invoice creation for DELETION application {} ({}) — DELETION applications are not billed",
                     input.applicationId(), input.applicationBusinessId());
            return;
        }

        final InvoiceItem newInvoiceItem = createInvoiceItem(input);
        final Invoice newInvoice = createSingleInvoiceAndPublishCommand(newInvoiceItem, input.applicationType());
        publishTransactionalEventsPort.publishBillingCreatedEvent(newInvoiceItem.getBilling());

        log.info("Created invoiceItem {} with invoice {} for application {} ({} - {})",
                 newInvoiceItem.getId(), newInvoice.getId(), input.applicationId(), input.applicationType(), input.registrationDetailType());
    }

    private InvoiceItem createInvoiceItem(final Input input) {
        final var billing = ApplicationBillingCalculationService.calculate(input.registrationDetailType(), input.applicationType());

        return storeInvoiceItemPort.store(InvoiceItem.createNew(
                input.applicationBusinessId(),
                input.applicationId(),
                billing,
                ControlOffice.BAZG,
                input.businessPartnerId(),
                null));
    }

    private Invoice createSingleInvoiceAndPublishCommand(final InvoiceItem invoiceItem, final ApplicationType applicationType) {

        final Invoice newInvoice = createInvoice(invoiceItem, applicationType);
        final Invoice storedInvoice = storeInvoicePort.store(newInvoice);

        this.publishSalesOrderCommandService.publishInvoiceCreation(storedInvoice);
        return storedInvoice;
    }

    private Invoice createInvoice(final InvoiceItem invoiceItem, final ApplicationType applicationType) {
        final var applicationBilling = (ApplicationBilling) invoiceItem.getBilling();
        final int paymentDueDays = getPaymentDueDays(applicationBilling, applicationType);
        final var sendPaymentReminder = shouldSendPaymentReminder(applicationBilling, applicationType);

        return Invoice.createNewForApplication(
                invoiceItem.getBusinessPartnerId(),
                List.of(invoiceItem),
                paymentDueDays,
                sendPaymentReminder);
    }

    private int getPaymentDueDays(final ApplicationBilling applicationBilling, final ApplicationType applicationType) {
        if (hasShortPaymentDueWithoutReminder(applicationBilling, applicationType)) {
            return SHORT_PAYMENT_DUE_DAYS;
        }
        return APPLICATION_PAYMENT_DUE_DAYS;
    }

    private boolean shouldSendPaymentReminder(final ApplicationBilling applicationBilling, final ApplicationType applicationType) {
        return !hasShortPaymentDueWithoutReminder(applicationBilling, applicationType);
    }

    private boolean hasShortPaymentDueWithoutReminder(final ApplicationBilling applicationBilling, final ApplicationType applicationType) {
        final var registrationDetailType = applicationBilling.getRegistrationDetailType();
        if (registrationDetailType == LicenceType.PURCHASE_REGISTRATION || registrationDetailType == LicenceType.PURCHASE_LICENCE) {
            return true;
        }
        if (registrationDetailType == LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING) {
            return applicationType == ApplicationType.NEW_REGISTRATION;
        }
        return applicationType == ApplicationType.RENEWAL;
    }
}
