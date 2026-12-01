package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForRegistrationUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetRegistrationPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.CostCalculationNotImplementedForTypeException;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CreateInvoiceItemForRegistrationHandlerIT extends ITBase {

    private final CreateInvoiceItemForRegistrationHandler handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;
    @MockitoBean
    private PublishSalesOrderCommandService publishSalesOrderCommandService;
    @MockitoBean
    private GetRegistrationPort getRegistrationPort;

    @Test
    void whenPurchaseRegistration_thenCreateInvoiceItemAndInvoiceAndPublishEventAndCommand() {
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                UUID.randomUUID(),
                "PMRM-000368",
                LicenceType.PURCHASE_REGISTRATION,
                "bp_156e",
                List.of(new CreateInvoiceItemForRegistrationUseCase.RegistrationReference(UUID.randomUUID(), LicenceType.PURCHASE_REGISTRATION))
        );
        stubRegistration(input.registrationId(), LicenceType.PURCHASE_REGISTRATION, LocalDate.now().minusYears(2));

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.registrationId(), List.of(Billing.BillingType.REGISTRATION)).orElseThrow();
        assertThat(foundInvoiceItem.getBillableBusinessId()).isEqualTo(input.registrationBusinessId());
        assertThat(foundInvoiceItem.getOffice()).isEqualTo(ControlOffice.BAZG);
        assertThat(foundInvoiceItem.getBusinessPartnerId()).isEqualTo(input.businessPartnerId());
        assertThat(foundInvoiceItem.getIntermediaryBusinessPartnerId()).isNull();

        final var registrationBilling = (RegistrationBilling) foundInvoiceItem.getBilling();
        assertThat(registrationBilling.getRegistrationDetailType()).isEqualTo(LicenceType.PURCHASE_REGISTRATION);
        assertThat(registrationBilling.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(2000));
        assertThat(registrationBilling.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.PURCHASE_MELTING_GOODS);
        assertThat(registrationBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2000));
        assertThat(registrationBilling.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2000));

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(invoice.getBillableKind()).isEqualTo(BillableKind.REGISTRATION);
        assertThat(invoice.getOffice()).isEqualTo(ControlOffice.BAZG);
        assertThat(invoice.getBusinessPartnerId()).isEqualTo(input.businessPartnerId());
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        final var billingArgumentCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingArgumentCaptor.capture());
        assertThat(billingArgumentCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());

        final var invoiceArgumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishSalesOrderCommandService).publishInvoiceCreation(invoiceArgumentCaptor.capture());
        assertThat(invoiceArgumentCaptor.getValue().getId()).isEqualTo(invoice.getId());
        verify(getRegistrationPort).getById(input.registrationId());
    }

    @Test
    void whenMeltersLicence_thenCreateInvoiceItemAndInvoiceAndPublishEventAndCommand() {
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                UUID.randomUUID(),
                "PMRM-000371",
                LicenceType.MELTERS_LICENCE,
                "bp_melters",
                List.of()
        );
        stubRegistration(input.registrationId(), LicenceType.MELTERS_LICENCE, LocalDate.now().minusYears(2));

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.registrationId(), List.of(Billing.BillingType.REGISTRATION)).orElseThrow();
        final var registrationBilling = (RegistrationBilling) foundInvoiceItem.getBilling();
        assertThat(registrationBilling.getRegistrationDetailType()).isEqualTo(LicenceType.MELTERS_LICENCE);
        assertThat(registrationBilling.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(registrationBilling.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);
        assertThat(registrationBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(registrationBilling.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(1000));

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenAssayerLicence_thenCreateInvoiceItemAndInvoiceAndPublishEventAndCommand() {
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                UUID.randomUUID(),
                "PMRM-000372",
                LicenceType.ASSAYER_LICENCE,
                "bp_assayer",
                List.of()
        );
        stubRegistration(input.registrationId(), LicenceType.ASSAYER_LICENCE, LocalDate.now().minusYears(2));

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.registrationId(), List.of(Billing.BillingType.REGISTRATION)).orElseThrow();
        final var registrationBilling = (RegistrationBilling) foundInvoiceItem.getBilling();
        assertThat(registrationBilling.getRegistrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
        assertThat(registrationBilling.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(registrationBilling.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.PROFESSIONAL_LICENSE_TRADER);
        assertThat(registrationBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(registrationBilling.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(5000));

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void givenAdditionalLicenceForTradingInBankingRegisteredMidPreviousYear_thenCreateInvoiceItemWithProRatedCostsAndPublishEventAndCommand() {
        final var registeredOn = LocalDate.of(LocalDate.now().getYear() - 1, 7, 1);
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                UUID.randomUUID(),
                "PMRM-000374",
                LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING,
                "bp_bank_trade",
                List.of()
        );
        stubRegistration(input.registrationId(), LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, registeredOn);

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.registrationId(), List.of(Billing.BillingType.REGISTRATION)).orElseThrow();
        final var registrationBilling = (RegistrationBilling) foundInvoiceItem.getBilling();
        assertThat(registrationBilling.getRegistrationDetailType()).isEqualTo(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
        assertThat(registrationBilling.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(2500));
        assertThat(registrationBilling.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.BANK_TRADE_FEES);
        assertThat(registrationBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2500));
        assertThat(registrationBilling.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2500));

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void givenBusinessPartnerAlreadyHasAssayerLicence_whenMeltersLicenceSurveillanceDue_thenSkipAndPublishNoEvents() {
        final var registrationId = UUID.randomUUID();
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                registrationId,
                "PMRM-000373",
                LicenceType.MELTERS_LICENCE,
                "bp_melters_and_assayer",
                List.of(new CreateInvoiceItemForRegistrationUseCase.RegistrationReference(UUID.randomUUID(), LicenceType.ASSAYER_LICENCE))
        );

        handlerUnderTest.process(input);

        assertThat(invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(registrationId, List.of(Billing.BillingType.REGISTRATION))).isEmpty();
        verify(publishTransactionalEventsPort, never()).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService, never()).publishInvoiceCreation(any());
    }

    @ParameterizedTest
    @EnumSource(value = LicenceType.class, names = {"PURCHASE_REGISTRATION", "MELTERS_LICENCE", "ASSAYER_LICENCE", "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING"}, mode = EnumSource.Mode.EXCLUDE)
    void whenUnsupportedLicenceType_thenThrowAndPublishNoEvents(final LicenceType licenceType) {
        final var registrationId = UUID.randomUUID();
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                registrationId,
                "PMRM-000369",
                licenceType,
                "bp_unsupported",
                List.of()
        );
        stubRegistration(registrationId, licenceType, LocalDate.now().minusYears(2));

        assertThrows(CostCalculationNotImplementedForTypeException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(registrationId, List.of(Billing.BillingType.REGISTRATION))).isEmpty();
        verify(publishTransactionalEventsPort, never()).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService, never()).publishInvoiceCreation(any());
    }

    @ParameterizedTest
    @EnumSource(MarkType.class)
    void whenMarkType_thenThrowAndPublishNoEvents(final MarkType markType) {
        final var registrationId = UUID.randomUUID();
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                registrationId,
                "PMRM-000370",
                markType,
                "bp_unsupported",
                List.of()
        );
        stubRegistration(registrationId, LicenceType.PURCHASE_REGISTRATION, LocalDate.now().minusYears(2));

        assertThrows(CostCalculationNotImplementedForTypeException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(registrationId, List.of(Billing.BillingType.REGISTRATION))).isEmpty();
        verify(publishTransactionalEventsPort, never()).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService, never()).publishInvoiceCreation(any());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, bpId, true",
            "null, businessId, bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, null, bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, '', bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, null, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, '', false",
    }, nullValues = "null")
    void inputValidations(final UUID registrationId,
                          final String registrationBusinessId,
                          final String businessPartnerId,
                          final boolean expectedIsValid) {
        if (registrationId != null) {
            stubRegistration(registrationId, LicenceType.PURCHASE_REGISTRATION, LocalDate.now().minusYears(2));
        }
        final var input = new CreateInvoiceItemForRegistrationUseCase.Input(
                registrationId,
                registrationBusinessId,
                LicenceType.PURCHASE_REGISTRATION,
                businessPartnerId,
                List.of()
        );

        if (expectedIsValid) {
            assertDoesNotThrow(() -> handlerUnderTest.process(input));
        } else {
            assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));
        }
    }

    private void stubRegistration(final UUID registrationId, final LicenceType registrationDetailType, final LocalDate registeredOn) {
        when(getRegistrationPort.getById(registrationId)).thenReturn(new GetRegistrationPort.Output(
                registrationId,
                "businessId",
                "businessPartnerId",
                registrationDetailType,
                true,
                registeredOn,
                registeredOn,
                null));
    }
}
