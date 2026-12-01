package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForApplicationUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.CostCalculationNotImplementedForCombinationException;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CreateInvoiceItemForApplicationHandlerIT extends ITBase {

    private final CreateInvoiceItemForApplicationHandler handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;
    @MockitoBean
    private PublishSalesOrderCommandService publishSalesOrderCommandService;

    @Test
    void whenResponsibilityMarkNewRegistration_thenCreateInvoiceItemAndBillingAndPublishEventAndCommand() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "RM_389",
                MarkType.RESPONSIBILITY_MARK,
                ApplicationType.NEW_REGISTRATION,
                "bp_156e"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        this.assertBilling((ApplicationBilling) foundInvoiceItem.getBilling(), input, BigDecimal.valueOf(800));
        this.assertInvoice(foundInvoiceItem.getInvoice(), input);

        final var billingArgumentCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingArgumentCaptor.capture());
        assertThat(billingArgumentCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenResponsibilityMarkRenewal_thenCreateInvoiceItemWith800CostAnd30DaysWithoutReminderAndPublishEvents() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "RM_RENEWAL_001",
                MarkType.RESPONSIBILITY_MARK,
                ApplicationType.RENEWAL,
                "bp_renewal"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        this.assertBilling((ApplicationBilling) foundInvoiceItem.getBilling(), input, BigDecimal.valueOf(800));
        assertThat(foundInvoiceItem.getInvoice().getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(foundInvoiceItem.getInvoice().isSendPaymentReminder()).isFalse();

        final var billingArgumentCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingArgumentCaptor.capture());
        assertThat(billingArgumentCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @ParameterizedTest(name = "{0} + RENEWAL")
    @CsvSource({
            "INDIVIDUAL_MELTERS_MARK",
    })
    void whenNotYetSupportedMarkRenewalCombination_thenThrowAndPublishNoEvents(final MarkType markType) {
        final var applicationId = UUID.randomUUID();
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                "RENEWAL_UNSUPPORTED_001",
                markType,
                ApplicationType.RENEWAL,
                "bp_renewal"
        );

        assertThrows(CostCalculationNotImplementedForCombinationException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(applicationId, List.of(Billing.BillingType.APPLICATION))).isEmpty();
        verify(publishTransactionalEventsPort, never()).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService, never()).publishInvoiceCreation(any());
    }

    @Test
    void givenIndividualMeltersLicenceRenewal_whenProcessed_thenCreateInvoiceWithShortPaymentDue() {
        final var applicationId = UUID.randomUUID();
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                "IML_RENEWAL_001",
                LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                ApplicationType.RENEWAL,
                "bp_iml_renewal"
        );

        handlerUnderTest.process(input);

        final var invoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(applicationId, List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        assertThat(((ApplicationBilling) invoiceItem.getBilling()).getRegistrationCosts()).isEqualByComparingTo(BigDecimal.valueOf(200));

        final var invoice = invoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(invoice.getCreationDate().toLocalDate().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @ParameterizedTest
    @CsvSource({
            "NEW_REGISTRATION, 90, true",
            "RENEWAL, 30, false"
    })
    void givenCollectiveResponsibilityMarkApplication_whenProcessed_thenCreateInvoiceWithExpectedPaymentTerms(
            final ApplicationType applicationType, final int expectedPaymentDueDays, final boolean expectedSendPaymentReminder) {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "CRM_001",
                MarkType.COLLECTIVE_RESPONSIBILITY_MARK,
                applicationType,
                "bp_crm"
        );

        handlerUnderTest.process(input);

        final var invoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        assertThat(((ApplicationBilling) invoiceItem.getBilling()).getRegistrationCosts()).isEqualByComparingTo(BigDecimal.valueOf(800));

        final var invoice = invoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(invoice.getCreationDate().toLocalDate().plusDays(expectedPaymentDueDays));
        assertThat(invoice.isSendPaymentReminder()).isEqualTo(expectedSendPaymentReminder);

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenDeletionApplication_thenSkipInvoiceCreationAndPublishNoEvents() {
        final var applicationId = UUID.randomUUID();
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                "RM_DEL_001",
                MarkType.RESPONSIBILITY_MARK,
                ApplicationType.DELETION,
                "bp_deletion"
        );

        handlerUnderTest.process(input);

        assertThat(invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(applicationId, List.of(Billing.BillingType.APPLICATION))).isEmpty();
        verify(publishTransactionalEventsPort, never()).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService, never()).publishInvoiceCreation(any());
    }

    @Test
    void whenUnsupportedCombination_thenThrowCostCalculationNotImplementedForCombinationException() {
        final var applicationId = UUID.randomUUID();
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                "AG_001",
                AgreementType.AGREEMENT_TYPE_ONE,
                ApplicationType.NEW_REGISTRATION,
                "bp_ag"
        );

        assertThrows(CostCalculationNotImplementedForCombinationException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(applicationId, List.of(Billing.BillingType.APPLICATION))).isEmpty();
        verify(publishTransactionalEventsPort, never()).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService, never()).publishInvoiceCreation(any());
    }

    @Test
    void whenIndividualMeltersMarkNewRegistration_thenCreateInvoiceItemWith200Cost() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "IMM_001",
                MarkType.INDIVIDUAL_MELTERS_MARK,
                ApplicationType.NEW_REGISTRATION,
                "bp_imm"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertBilling((ApplicationBilling) foundInvoiceItem.getBilling(), input, BigDecimal.valueOf(200));
    }

    @Test
    void whenIndividualMeltersLicenceNewRegistration_thenCreateInvoiceItemWith200Cost() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "IML_001",
                LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                ApplicationType.NEW_REGISTRATION,
                "bp_iml"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertBilling((ApplicationBilling) foundInvoiceItem.getBilling(), input, BigDecimal.valueOf(200));

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(invoice.getCreationDate().toLocalDate().plusDays(90));
        assertThat(invoice.isSendPaymentReminder()).isTrue();
    }

    @Test
    void whenPurchaseRegistrationNewRegistration_thenCreateInvoiceWithSurveillanceCostsAndDisabledReminder() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "PR_001",
                LicenceType.PURCHASE_REGISTRATION,
                ApplicationType.NEW_REGISTRATION,
                "bp_purchase_registration"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(2000));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.PURCHASE_MELTING_GOODS);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        final var billingArgumentCaptor = ArgumentCaptor.forClass(Billing.class);
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingArgumentCaptor.capture());
        assertThat(billingArgumentCaptor.getValue().getId()).isEqualTo(foundInvoiceItem.getBilling().getId());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenMeltersLicenceNewRegistration_thenCreateInvoiceWith1000CostAndEnabledReminder() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "ML_001",
                LicenceType.MELTERS_LICENCE,
                ApplicationType.NEW_REGISTRATION,
                "bp_ml"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(1000));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(90));
        assertThat(invoice.isSendPaymentReminder()).isTrue();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenMeltersMarkNewRegistration_thenCreateInvoiceWith200CostAndEnabledReminder() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "MM_001",
                MarkType.MELTERS_MARK,
                ApplicationType.NEW_REGISTRATION,
                "bp_mm"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(200));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(90));
        assertThat(invoice.isSendPaymentReminder()).isTrue();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenAssayerLicenceNewRegistration_thenCreateInvoiceWith1500CostAndEnabledReminder() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "AL_001",
                LicenceType.ASSAYER_LICENCE,
                ApplicationType.NEW_REGISTRATION,
                "bp_al"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(1500));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.PROFESSIONAL_LICENSE_TRADER);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(90));
        assertThat(invoice.isSendPaymentReminder()).isTrue();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenAssayersMarkNewRegistration_thenCreateInvoiceWith200CostAndEnabledReminder() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "AM_001",
                MarkType.ASSAYERS_MARK,
                ApplicationType.NEW_REGISTRATION,
                "bp_am"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(200));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.PROFESSIONAL_LICENSE_TRADER);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(90));
        assertThat(invoice.isSendPaymentReminder()).isTrue();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenMeltersLicenceRenewal_thenCreateInvoiceWith1000CostAndDisabledReminder() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "ML_RENEWAL_001",
                LicenceType.MELTERS_LICENCE,
                ApplicationType.RENEWAL,
                "bp_ml_renewal"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(1000));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @ParameterizedTest
    @CsvSource({
            "NEW_REGISTRATION",
            "RENEWAL"
    })
    void whenPurchaseLicence_thenCreateInvoiceWith2500CostAndDisabledReminder(final ApplicationType applicationType) {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "PL_001",
                LicenceType.PURCHASE_LICENCE,
                applicationType,
                "bp_purchase_licence"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(2500));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.PURCHASE_MELTING_GOODS);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    @Test
    void whenAdditionalLicenceForTradingInBankingNewRegistration_thenCreateInvoiceWith2500CostAndDisabledReminder() {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                UUID.randomUUID(),
                "TL_001",
                LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING,
                ApplicationType.NEW_REGISTRATION,
                "bp_bank_trade"
        );

        handlerUnderTest.process(input);

        final var foundInvoiceItem = invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(input.applicationId(), List.of(Billing.BillingType.APPLICATION)).orElseThrow();
        this.assertInvoiceItem(foundInvoiceItem, input);
        final var applicationBilling = (ApplicationBilling) foundInvoiceItem.getBilling();
        this.assertBilling(applicationBilling, input, BigDecimal.valueOf(2500));
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.BANK_TRADE_FEES);

        final var invoice = foundInvoiceItem.getInvoice();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(invoice.isSendPaymentReminder()).isFalse();

        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
        verify(publishSalesOrderCommandService).publishInvoiceCreation(any());
    }

    private void assertInvoiceItem(final InvoiceItem invoiceItemToCheck, final CreateInvoiceItemForApplicationUseCase.Input input) {
        assertThat(invoiceItemToCheck.getBillableId()).isEqualTo(input.applicationId());
        assertThat(invoiceItemToCheck.getBillableBusinessId()).isEqualTo(input.applicationBusinessId());
        assertThat(invoiceItemToCheck.getOffice()).isEqualTo(ControlOffice.BAZG);
        assertThat(invoiceItemToCheck.getBusinessPartnerId()).isEqualTo(input.businessPartnerId());
        assertThat(invoiceItemToCheck.getIntermediaryBusinessPartnerId()).isNull();
    }

    private void assertBilling(final ApplicationBilling billingToCheck, final CreateInvoiceItemForApplicationUseCase.Input input, final BigDecimal expectedCost) {
        assertThat(billingToCheck.getId()).isNotNull();
        assertThat(billingToCheck.getBillingType()).isEqualTo(Billing.BillingType.APPLICATION);
        assertThat(billingToCheck.getRegistrationDetailType()).isEqualTo(input.registrationDetailType());
        assertThat(billingToCheck.getRegistrationCosts()).isEqualByComparingTo(expectedCost);
        assertThat(billingToCheck.getRegistrationFeeRubric()).isNotNull();
        assertThat(billingToCheck.getShippingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(billingToCheck.getPackingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(billingToCheck.getTotalCostNoVat()).isEqualByComparingTo(expectedCost);
        assertThat(billingToCheck.getTotalCostWithVat()).isEqualByComparingTo(expectedCost);
        assertThat(billingToCheck.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(billingToCheck.getVat().getVatPercent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(billingToCheck.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    private void assertInvoice(final Invoice invoiceToCheck, final CreateInvoiceItemForApplicationUseCase.Input input) {
        assertThat(invoiceToCheck.getBusinessId())
                .isNotNull()
                .matches("^\\d{6}-PMIS-00-\\d{6}$");
        assertThat(invoiceToCheck.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(invoiceToCheck.getBillableKind()).isEqualTo(BillableKind.APPLICATION);
        assertThat(invoiceToCheck.getOffice()).isEqualTo(ControlOffice.BAZG);
        assertThat(invoiceToCheck.getBusinessPartnerId()).isEqualTo(input.businessPartnerId());
        assertThat(invoiceToCheck.getIntermediaryBusinessPartnerId()).isNull();
        assertThat(invoiceToCheck.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(90));
        assertThat(invoiceToCheck.isSendPaymentReminder()).isTrue();
    }

    @ParameterizedTest
    @CsvSource(value = {
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, RESPONSIBILITY_MARK, NEW_REGISTRATION, bpId, true",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, RESPONSIBILITY_MARK, RENEWAL, bpId, true",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, RESPONSIBILITY_MARK, DELETION, bpId, true",
            "null, businessId, RESPONSIBILITY_MARK, NEW_REGISTRATION, bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, null, RESPONSIBILITY_MARK, NEW_REGISTRATION, bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, '', RESPONSIBILITY_MARK, NEW_REGISTRATION, bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, null, NEW_REGISTRATION, bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, RESPONSIBILITY_MARK, null, bpId, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, RESPONSIBILITY_MARK, NEW_REGISTRATION, null, false",
            "3c29afa5-2918-4135-9d0f-b967581566cb, businessId, RESPONSIBILITY_MARK, NEW_REGISTRATION, '', false",
    }, nullValues = "null")
    void inputValidations(final UUID applicationId,
                          final String applicationBusinessId,
                          final MarkType markType,
                          final ApplicationType applicationType,
                          final String businessPartnerId,
                          final boolean expectedIsValid) {
        final var input = new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                markType,
                applicationType,
                businessPartnerId
        );

        if (expectedIsValid) {
            assertDoesNotThrow(() -> handlerUnderTest.process(input));
        } else {
            assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));
        }
    }

}
