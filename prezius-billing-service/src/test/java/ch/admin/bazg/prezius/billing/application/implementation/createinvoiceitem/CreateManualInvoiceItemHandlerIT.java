package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateManualInvoiceItemUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.togglz.core.context.FeatureContext;
import org.togglz.core.repository.FeatureState;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import static ch.admin.bazg.prezius.billing.domain.FeeRubric.ANALYSIS_AND_EXPERTISE_WITH_VAT;
import static ch.admin.bazg.prezius.billing.domain.FeeRubric.HALLMARKING;
import static ch.admin.bazg.prezius.billing.config.FeatureFlags.DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CreateManualInvoiceItemHandlerIT extends ITBase {

    private final CreateManualInvoiceItemUseCase handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @BeforeEach
    void setUp() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("bp_001")));
    }

    @AfterEach
    void restoreFeatureFlag() {
        setFeatureFlag(true);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void givenEitherFeatureFlagState_whenRegisteredRecipient_thenCreateInvoiceItemAndInvoice(final boolean enabled) {
        setFeatureFlag(enabled);
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-001",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(
                        HALLMARKING,
                        new BigDecimal("150.0")
                )),
                ControlOffice.BAZG,
                true
        );

        handlerUnderTest.process(input);

        final InvoiceItem foundInvoiceItem = invoiceItemRepository.findAll().getFirst();
        assertInvoiceItem(foundInvoiceItem, input);
        final Invoice foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        assertInvoice(foundInvoice, input);

        final ArgumentCaptor<Billing> billingCaptor = ArgumentCaptor.forClass(Billing.class);
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(billingCaptor.capture());
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());

        assertThat(billingCaptor.getValue().getInvoiceItem().getInvoice().getId())
                .isEqualTo(invoiceCaptor.getValue().getId())
                .isEqualTo(foundInvoice.getId());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "bp_001, MANUAL-2025-001, true",
            "null, MANUAL-2025-001, false",
            "'', MANUAL-2025-001, false",
            "bp_001, null, false",
            "bp_001, '', false",
    }, nullValues = "null")
    void inputValidations(final String businessPartnerId, final String billableBusinessId, final boolean expectedIsValid) {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                businessPartnerId,
                billableBusinessId,
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(
                        HALLMARKING,
                        new BigDecimal("150.0")
                )),
                ControlOffice.BAZG,
                true
        );

        if (expectedIsValid) {
            assertDoesNotThrow(() -> handlerUnderTest.process(input));
            verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
            verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(any());
        } else {
            assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));
            verifyNoInteractions(publishTransactionalEventsPort);
        }
    }

    @ParameterizedTest
    @CsvSource({"BIEC, true", "CDFC, true", "CDFC, false"})
    void givenSupportedExternalRecipient_whenCreatingInvoice_thenPersistAddressAndPublishForTenant(
            final ControlOffice office, final boolean enabled) {
        setFeatureFlag(enabled);
        businessPartnerRepository.deleteAll();
        final var input = new CreateManualInvoiceItemUseCase.Input(
                null,
                "MANUAL-2025-002",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(
                        HALLMARKING,
                        new BigDecimal("150.0")
                )),
                office,
                new CreateManualInvoiceItemUseCase.Input.ExternalRecipient(
                        "Max Muster", "Bahnhofstrasse", "12a", "Bern", "3003", "CH", "de"),
                office != ControlOffice.CDFC);

        handlerUnderTest.process(input);

        final Invoice foundInvoice = invoiceRepository.findAll().getFirst();
        assertThat(foundInvoice.getBusinessPartnerId()).isNull();
        assertThat(foundInvoice.getExternalRecipient().getName()).isEqualTo("Max Muster");
        assertThat(foundInvoice.getExternalRecipient().getAddressStreet()).isEqualTo("Bahnhofstrasse");
        assertThat(foundInvoice.getExternalRecipient().getAddressNumber()).isEqualTo("12a");
        assertThat(foundInvoice.getExternalRecipient().getAddressCity()).isEqualTo("Bern");
        assertThat(foundInvoice.getExternalRecipient().getAddressZipCode()).isEqualTo("3003");
        assertThat(foundInvoice.getExternalRecipient().getAddressCountry()).isEqualTo("CH");
        assertThat(foundInvoice.getExternalRecipient().getCorrespondenceLanguage()).isEqualTo("de");
        assertThat(invoiceItemRepository.findAll().getFirst().getBusinessPartnerId()).isNull();
        if (office == ControlOffice.CDFC) {
            verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        } else {
            verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                    argThat(invoice -> invoice.getId().equals(foundInvoice.getId())),
                    argThat(recipient -> recipient.getId() == null && recipient.getName().equals("Max Muster")),
                    isNull(), eq(false), eq(false));
        }
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(any());
        verify(publishTransactionalEventsPort).publishBillingCreatedEvent(any());
    }

    @Test
    void givenFeatureDisabled_whenCreatingExternalBazgInvoice_thenRejectBeforePersistenceAndPublication() {
        setFeatureFlag(false);
        final var input = new CreateManualInvoiceItemUseCase.Input(null, "EXTERNAL",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, BigDecimal.TEN)),
                ControlOffice.BIEC, new CreateManualInvoiceItemUseCase.Input.ExternalRecipient(
                        "Max Muster", "Bahnhofstrasse", "12a", "Bern", "3003", "CH", "de"), true);

        assertThrows(ExternalInvoiceRecipientNotEnabledException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceRepository.findAll()).isEmpty();
        assertThat(invoiceItemRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    private static void setFeatureFlag(final boolean enabled) {
        FeatureContext.getFeatureManager().setFeatureState(new FeatureState(DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION, enabled));
    }

    @Test
    void whenBusinessPartnerNotFound_thenThrowBusinessPartnerNotFoundException() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "unknown_bp",
                "MANUAL-2025-001",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(
                        HALLMARKING,
                        new BigDecimal("150.0")
                )),
                ControlOffice.BAZG,
                true
        );

        assertThrows(BusinessPartnerNotFoundException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findAll()).isEmpty();
        assertThat(invoiceRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void whenNullInvoiceItems_thenThrowConstraintViolationException() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-001",
                null,
                ControlOffice.BAZG,
                true
        );

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void whenNullControlOffice_thenThrowConstraintViolationException() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-001",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("150.0"))),
                null,
                true
        );

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));
        assertThat(invoiceRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void whenBazgEmployeeWithBiecOffice_thenInvoiceItemAndInvoiceAreStoredWithBiecOffice() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-006",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("150.0"))),
                ControlOffice.BIEC,
                true
        );

        handlerUnderTest.process(input);

        final InvoiceItem foundInvoiceItem = invoiceItemRepository.findAll().getFirst();
        assertThat(foundInvoiceItem.getOffice()).isEqualTo(ControlOffice.BIEC);
        final Invoice foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        assertThat(foundInvoice.getOffice()).isEqualTo(ControlOffice.BIEC);
        assertThat(foundInvoice.getBusinessId()).matches("^\\d{6}-PMIS-02-\\d{6}$");
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
        assertThat(invoiceCaptor.getValue().getOffice()).isEqualTo(ControlOffice.BIEC);
    }

    @Test
    void whenNeEmployeeWithCdfcAndHallmarkingPositions_thenInvoiceItemAndInvoiceAreStoredForTenantNe() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-007",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("150.0"))),
                ControlOffice.CDFC,
                false
        );

        handlerUnderTest.process(input);

        final InvoiceItem foundInvoiceItem = invoiceItemRepository.findAll().getFirst();
        assertThat(foundInvoiceItem.getOffice()).isEqualTo(ControlOffice.CDFC);
        assertThat(foundInvoiceItem.getTenant()).isEqualTo(Tenant.NE);
        final Invoice foundInvoice = invoiceRepository.findById(foundInvoiceItem.getInvoice().getId()).orElseThrow();
        assertThat(foundInvoice.getOffice()).isEqualTo(ControlOffice.CDFC);
        assertThat(foundInvoice.getTenant()).isEqualTo(Tenant.NE);
        assertThat(foundInvoice.getBusinessId()).matches("^\\d{6}-PMIS-09-\\d{6}$");
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceCaptor.capture());
        assertThat(invoiceCaptor.getValue().getOffice()).isEqualTo(ControlOffice.CDFC);
    }

    @Test
    void whenNeEmployeeWithOfficeOtherThanCdfc_thenThrowConstraintViolationExceptionAndCreateNoInvoice() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-008",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("150.0"))),
                ControlOffice.BIEC,
                false
        );

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findAll()).isEmpty();
        assertThat(invoiceRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void whenNeEmployeeWithPositionOtherThanHallmarking_thenThrowConstraintViolationExceptionAndCreateNoInvoice() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-009",
                List.of(
                        new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("150.0")),
                        new CreateManualInvoiceItemUseCase.Input.Position(ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("50.0"))
                ),
                ControlOffice.CDFC,
                false
        );

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findAll()).isEmpty();
        assertThat(invoiceRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void whenBazgEmployeeWithCdfc_thenThrowConstraintViolationExceptionAndCreateNoInvoice() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-010",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("150.0"))),
                ControlOffice.CDFC,
                true
        );

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(input));

        assertThat(invoiceItemRepository.findAll()).isEmpty();
        assertThat(invoiceRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    @Transactional
    void whenFeeRubricWithVat_thenVatIsCalculatedAndStoredOnPositionAndBilling() {
        final var expectedVat1 = Vat.builder()
                .vatSubjectAmount(new BigDecimal("100.00"))
                .vatPercent(new BigDecimal("8.10"))
                .vatAmount(new BigDecimal("8.10"))
                .build();
        final var expectedVat2 = Vat.builder()
                .vatSubjectAmount(new BigDecimal("200.00"))
                .vatPercent(new BigDecimal("8.10"))
                .vatAmount(new BigDecimal("16.20"))
                .build();
        final var expectedPosition1 = ManualBillingPosition.createNew(
                0, ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("100.00"), new BigDecimal("108.10"), expectedVat1);
        final var expectedPosition2 = ManualBillingPosition.createNew(
                0, ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("200.00"), new BigDecimal("216.20"), expectedVat2);
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-002",
                List.of(
                        new CreateManualInvoiceItemUseCase.Input.Position(ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("100.00")),
                        new CreateManualInvoiceItemUseCase.Input.Position(ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("200.00"))
                ),
                ControlOffice.BAZG,
                true
        );

        handlerUnderTest.process(input);

        final InvoiceItem foundInvoiceItem = invoiceItemRepository.findAll().getFirst();
        final ManualBilling manualBilling = (ManualBilling) foundInvoiceItem.getBilling();
        final List<ManualBillingPosition> positions = sortedByCostNoVat(manualBilling);

        assertThat(positions).hasSize(2);
        assertPosition(positions.get(0), expectedPosition1);
        assertPosition(positions.get(1), expectedPosition2);

        assertThat(manualBilling.getTotalCostNoVat()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getTotalCostWithVat()).isEqualByComparingTo("324.30");
        assertThat(manualBilling.getVat().getVatSubjectAmount()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getVat().getVatPercent()).isEqualByComparingTo("8.10");
        assertThat(manualBilling.getVat().getVatAmount()).isEqualByComparingTo("24.30");
    }

    @Test
    @Transactional
    void whenFeeRubricWithoutVat_thenZeroVatWithApplicablePercentageIsStoredOnPositionAndBilling() {
        final var expectedVat = Vat.builder()
                .vatSubjectAmount(BigDecimal.ZERO)
                .vatPercent(new BigDecimal("8.10"))
                .vatAmount(BigDecimal.ZERO)
                .build();
        final var expectedPosition1 = ManualBillingPosition.createNew(
                0, HALLMARKING, new BigDecimal("100.00"), new BigDecimal("100.00"), expectedVat);
        final var expectedPosition2 = ManualBillingPosition.createNew(
                0, HALLMARKING, new BigDecimal("200.00"), new BigDecimal("200.00"), expectedVat);
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-003",
                List.of(
                        new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("100.00")),
                        new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("200.00"))
                ),
                ControlOffice.BAZG,
                true
        );

        handlerUnderTest.process(input);

        final InvoiceItem foundInvoiceItem = invoiceItemRepository.findAll().getFirst();
        final ManualBilling manualBilling = (ManualBilling) foundInvoiceItem.getBilling();
        final List<ManualBillingPosition> positions = sortedByCostNoVat(manualBilling);

        assertThat(positions).hasSize(2);
        assertPosition(positions.get(0), expectedPosition1);
        assertPosition(positions.get(1), expectedPosition2);

        assertThat(manualBilling.getTotalCostNoVat()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getTotalCostWithVat()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getVat().getVatSubjectAmount()).isEqualByComparingTo("0.00");
        assertThat(manualBilling.getVat().getVatPercent()).isEqualByComparingTo("8.10");
        assertThat(manualBilling.getVat().getVatAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    @Transactional
    void whenMixedFeeRubricsWithAndWithoutVat_thenVatIsOnlyAppliedToEligiblePositions() {
        final var expectedVat1 = Vat.builder()
                .vatSubjectAmount(new BigDecimal("100.00"))
                .vatPercent(new BigDecimal("8.10"))
                .vatAmount(new BigDecimal("8.10"))
                .build();
        final var expectedPosition1 = ManualBillingPosition.createNew(
                0, ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("100.00"), new BigDecimal("108.10"), expectedVat1);
        final var expectedVat2 = Vat.builder()
                .vatSubjectAmount(BigDecimal.ZERO)
                .vatPercent(new BigDecimal("8.10"))
                .vatAmount(BigDecimal.ZERO)
                .build();
        final var expectedPosition2 = ManualBillingPosition.createNew(
                0, HALLMARKING, new BigDecimal("200.00"), new BigDecimal("200.00"), expectedVat2);
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001",
                "MANUAL-2025-005",
                List.of(
                        new CreateManualInvoiceItemUseCase.Input.Position(ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("100.00")),
                        new CreateManualInvoiceItemUseCase.Input.Position(HALLMARKING, new BigDecimal("200.00"))
                ),
                ControlOffice.BAZG,
                true
        );

        handlerUnderTest.process(input);

        final InvoiceItem foundInvoiceItem = invoiceItemRepository.findAll().getFirst();
        final ManualBilling manualBilling = (ManualBilling) foundInvoiceItem.getBilling();
        final List<ManualBillingPosition> positions = sortedByCostNoVat(manualBilling);

        assertThat(positions).hasSize(2);
        assertPosition(positions.get(0), expectedPosition1);
        assertPosition(positions.get(1), expectedPosition2);

        assertThat(manualBilling.getTotalCostNoVat()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getTotalCostWithVat()).isEqualByComparingTo("308.10");
        assertThat(manualBilling.getVat().getVatSubjectAmount()).isEqualByComparingTo("100.00");
        assertThat(manualBilling.getVat().getVatPercent()).isEqualByComparingTo("8.10");
        assertThat(manualBilling.getVat().getVatAmount()).isEqualByComparingTo("8.10");
    }

    @Test
    @Transactional
    void whenFeeRubricWithVatAndNonChBusinessPartner_thenNoVatIsApplied() {
        final var expectedVat1 = Vat.builder()
                .vatSubjectAmount(new BigDecimal("100.00"))
                .vatPercent(BigDecimal.ZERO)
                .vatAmount(BigDecimal.ZERO)
                .build();
        final var expectedVat2 = Vat.builder()
                .vatSubjectAmount(new BigDecimal("200.00"))
                .vatPercent(BigDecimal.ZERO)
                .vatAmount(BigDecimal.ZERO)
                .build();
        final var expectedPosition1 = ManualBillingPosition.createNew(
                0, ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("100.00"), new BigDecimal("100.00"), expectedVat1);
        final var expectedPosition2 = ManualBillingPosition.createNew(
                0, ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("200.00"), new BigDecimal("200.00"), expectedVat2);
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_pl",
                "MANUAL-2025-004",
                List.of(
                        new CreateManualInvoiceItemUseCase.Input.Position(ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("100.00")),
                        new CreateManualInvoiceItemUseCase.Input.Position(ANALYSIS_AND_EXPERTISE_WITH_VAT, new BigDecimal("200.00"))
                ),
                ControlOffice.BAZG,
                true
        );
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("bp_pl").addressCountry("PL")));

        handlerUnderTest.process(input);

        final InvoiceItem foundInvoiceItem = invoiceItemRepository.findAll().getFirst();
        final ManualBilling manualBilling = (ManualBilling) foundInvoiceItem.getBilling();
        final List<ManualBillingPosition> positions = sortedByCostNoVat(manualBilling);

        assertThat(positions).hasSize(2);
        assertPosition(positions.get(0), expectedPosition1);
        assertPosition(positions.get(1), expectedPosition2);

        assertThat(manualBilling.getTotalCostNoVat()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getTotalCostWithVat()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getVat().getVatSubjectAmount()).isEqualByComparingTo("300.00");
        assertThat(manualBilling.getVat().getVatPercent()).isEqualByComparingTo("0.00");
        assertThat(manualBilling.getVat().getVatAmount()).isEqualByComparingTo("0.00");
    }

    private List<ManualBillingPosition> sortedByCostNoVat(final ManualBilling manualBilling) {
        return manualBilling.getManualBillingPositions().stream()
                .sorted(Comparator.comparing(ManualBillingPosition::getCostNoVat))
                .toList();
    }

    private void assertPosition(final ManualBillingPosition actual, final ManualBillingPosition expected) {
        assertThat(actual.getCostNoVat()).isEqualByComparingTo(expected.getCostNoVat());
        assertThat(actual.getVat().getVatSubjectAmount()).isEqualByComparingTo(expected.getVat().getVatSubjectAmount());
        assertThat(actual.getVat().getVatPercent()).isEqualByComparingTo(expected.getVat().getVatPercent());
        assertThat(actual.getVat().getVatAmount()).isEqualByComparingTo(expected.getVat().getVatAmount());
        assertThat(actual.getCostWithVat()).isEqualByComparingTo(expected.getCostWithVat());
    }

    private void assertInvoiceItem(final InvoiceItem invoiceItem, final CreateManualInvoiceItemUseCase.Input input) {
        assertThat(invoiceItem.getBillableId()).isNotNull();
        assertThat(invoiceItem.getBillableBusinessId()).isEqualTo(input.billableBusinessId());
        assertThat(invoiceItem.getOffice()).isEqualTo(input.controlOffice());
        assertThat(invoiceItem.getBusinessPartnerId()).isEqualTo(input.businessPartnerId());
        assertThat(invoiceItem.getIntermediaryBusinessPartnerId()).isNull();
        assertThat(invoiceItem.getBilling()).isNotNull();
        assertThat(invoiceItem.getBilling()).isInstanceOf(ManualBilling.class);
        assertThat(invoiceItem.getBilling().getBillingType()).isEqualTo(Billing.BillingType.MANUAL);
        assertThat(invoiceItem.getInvoice()).isNotNull();
    }

    private void assertInvoice(final Invoice invoice, final CreateManualInvoiceItemUseCase.Input input) {
        assertThat(invoice.getBusinessId())
                .isNotNull()
                .matches("^\\d{6}-PMIS-%s-\\d{6}$".formatted(input.controlOffice().getCode()));
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(invoice.getBillableKind()).isEqualTo(BillableKind.MANUAL);
        assertThat(invoice.getOffice()).isEqualTo(input.controlOffice());
        assertThat(invoice.getBusinessPartnerId()).isEqualTo(input.businessPartnerId());
        assertThat(invoice.getIntermediaryBusinessPartnerId()).isNull();
        assertThat(invoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
    }
}
