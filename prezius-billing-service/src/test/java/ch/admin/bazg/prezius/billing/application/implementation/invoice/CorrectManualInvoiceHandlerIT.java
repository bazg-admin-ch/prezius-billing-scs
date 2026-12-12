package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CorrectManualInvoiceUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.domainservice.manualbilling.ManualBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectCanceledInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectPendingSalesOrderException;
import ch.admin.bazg.prezius.billing.domain.exception.FeeRubricNotAllowedForInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceVersionConflictException;
import ch.admin.bazg.prezius.billing.domain.exception.ManualBillingPositionNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CorrectManualInvoiceHandlerIT extends ITBase {

    private static final AuthorizationInfo CAN_ACCESS_ALL = AuthorizationInfo.createCanAccessAll();

    private final CorrectManualInvoiceUseCase handlerUnderTest;
    private final PlatformTransactionManager transactionManager;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @BeforeEach
    void setUp() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("1000345")));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("100100")));
    }

    @Test
    void givenManualInvoiceWithExistingPositions_whenPositionIsUpdated_thenUpdatePositionAndPublishCorrectionCommand() {
        final List<ManualBillingPosition> positions = new ArrayList<>();
        positions.add(ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00")));
        positions.add(ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("50.00")));

        final var manualBilling = ManualBilling.createNew(
                positions,
                new BigDecimal("150.00"),
                new BigDecimal("150.00"),
                Vat.zeroVat()
        );

        final var invoiceItem = InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling));
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .sapSalesOrderId("SAP-123")
                .invoiceItems(List.of(invoiceItem))));

        final UUID positionId1 = positions.getFirst().getId();

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(positionId1, new BigDecimal("120.00"))),
                List.of(),
                CAN_ACCESS_ALL,
                false
        );

        handlerUnderTest.process(input);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            final var updatedInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
            assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
            assertThat(updatedInvoice.getCorrection()).isNotNull();
            assertThat(updatedInvoice.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
            assertThat(updatedInvoice.getCorrection().getReferencedSapSalesOrderId()).isEqualTo("SAP-123");

            final var manualPositions = updatedInvoice.getManualBillingPositions();
            assertThat(manualPositions).hasSize(2);
            assertThat(manualPositions.getFirst().getPrice()).isEqualByComparingTo(new BigDecimal("120.00"));
            assertThat(manualPositions.get(1).getPrice()).isEqualByComparingTo(new BigDecimal("50.00"));
        });

        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                argumentCaptor.capture(), any(), isNull(), eq(false), eq(true));
        final var publishedInvoice = argumentCaptor.getValue();
        assertThat(publishedInvoice.getId()).isEqualTo(storedInvoice.getId());

        final var snapshots = publishedInvoice.getCorrection().getPositionCorrectionSnapshot().updatedPositions();
        assertThat(snapshots).hasSize(1);
        assertThat(snapshots.getFirst().feeRubric()).isEqualTo(FeeRubric.HALLMARKING);
        assertThat(snapshots.getFirst().previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(snapshots.getFirst().newAmountWithVat()).isEqualByComparingTo(new BigDecimal("120.00"));
    }

    @Test
    void givenManualInvoiceWithVatPositions_whenUpdatingAndAddingPositions_thenPersistCorrectTotalsAndSnapshot() {
        final var businessPartner = businessPartnerGenerator.generate();
        final ManualBillingPosition updatedPosition = ManualBillingCalculationService.calculate(
                1, FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);
        final ManualBillingPosition unchangedPosition = ManualBillingCalculationService.calculate(
                2, FeeRubric.HALLMARKING, new BigDecimal("50.00"), businessPartner);
        final ManualBilling manualBilling = ManualBillingCalculationService.calculate(List.of(updatedPosition, unchangedPosition));
        final var invoiceItem = InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling));
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .sapSalesOrderId("SAP-123")
                .invoiceItems(List.of(invoiceItem))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(
                        updatedPosition.getId(), new BigDecimal("120.00"))),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(
                        FeeRubric.SHIPPING_FEES_WITH_VAT, new BigDecimal("30.00"))),
                CAN_ACCESS_ALL,
                true
        );

        handlerUnderTest.process(input);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            final var correctedInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
            final ManualBilling correctedBilling = correctedInvoice.getManualBilling().orElseThrow();
            assertThat(correctedBilling.getManualBillingPositions()).hasSize(3);
            assertThat(correctedBilling.getManualBillingPositions().getFirst().getCostNoVat())
                    .isEqualByComparingTo(new BigDecimal("120.00"));
            assertThat(correctedBilling.getManualBillingPositions().getFirst().getCostWithVat())
                    .isEqualByComparingTo(new BigDecimal("129.72"));
            assertThat(correctedBilling.getManualBillingPositions().get(1).getCostNoVat())
                    .isEqualByComparingTo(new BigDecimal("50.00"));
            assertThat(correctedBilling.getManualBillingPositions().get(2).getCostNoVat())
                    .isEqualByComparingTo(new BigDecimal("30.00"));
            assertThat(correctedBilling.getManualBillingPositions().get(2).getCostWithVat())
                    .isEqualByComparingTo(new BigDecimal("32.43"));
            assertThat(correctedBilling.getTotalCostNoVat()).isEqualByComparingTo(new BigDecimal("200.00"));
            assertThat(correctedBilling.getTotalCostWithVat()).isEqualByComparingTo(new BigDecimal("212.15"));
            assertThat(correctedBilling.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("150.00"));
            assertThat(correctedBilling.getVat().getVatAmount()).isEqualByComparingTo(new BigDecimal("12.15"));
        });

        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                argumentCaptor.capture(), any(), isNull(), eq(false), eq(true));
        final List<UpdatedPosition> snapshot = argumentCaptor.getValue().getCorrection().getPositionCorrectionSnapshot().updatedPositions();
        assertThat(snapshot).hasSize(2);
        assertThat(snapshot).anySatisfy(position -> {
            assertThat(position.feeRubric()).isEqualTo(FeeRubric.OTHER_SERVICES_WITH_VAT);
            assertThat(position.previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("108.10"));
            assertThat(position.newAmountWithVat()).isEqualByComparingTo(new BigDecimal("129.72"));
        });
        assertThat(snapshot).anySatisfy(position -> {
            assertThat(position.feeRubric()).isEqualTo(FeeRubric.SHIPPING_FEES_WITH_VAT);
            assertThat(position.previousAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(position.newAmountWithVat()).isEqualByComparingTo(new BigDecimal("32.43"));
        });
    }

    @Test
    void givenManualInvoiceWithSameRubric_whenNewPositionIsAdded_thenIncludeUnchangedPositionsInSnapshot() {
        final List<ManualBillingPosition> positions = new ArrayList<>();
        positions.add(ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00")));
        positions.add(ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("50.00")));

        final var manualBilling = ManualBilling.createNew(
                positions,
                new BigDecimal("150.00"),
                new BigDecimal("150.00"),
                Vat.zeroVat()
        );

        final var invoiceItem = InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling));
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .sapSalesOrderId("SAP-123")
                .invoiceItems(List.of(invoiceItem))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("30.00"))),
                CAN_ACCESS_ALL,
                false
        );

        handlerUnderTest.process(input);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            final var updatedInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
            final var manualPositions = updatedInvoice.getManualBillingPositions();
            assertThat(manualPositions).hasSize(3);
            assertThat(manualPositions.get(2).getPositionNumber()).isEqualTo(3);
            assertThat(manualPositions.get(2).getFeeRubric()).isEqualTo(FeeRubric.HALLMARKING);
            assertThat(manualPositions.get(2).getPrice()).isEqualByComparingTo(new BigDecimal("30.00"));
        });

        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                argumentCaptor.capture(), any(), isNull(), eq(false), eq(true));
        final var snapshots = argumentCaptor.getValue().getCorrection().getPositionCorrectionSnapshot().updatedPositions();

        assertThat(snapshots).hasSize(2);

        assertThat(snapshots).anySatisfy(s -> {
            assertThat(s.feeRubric()).isEqualTo(FeeRubric.HALLMARKING);
            assertThat(s.previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
            assertThat(s.newAmountWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        });

        assertThat(snapshots).anySatisfy(s -> {
            assertThat(s.feeRubric()).isEqualTo(FeeRubric.HALLMARKING);
            assertThat(s.previousAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(s.newAmountWithVat()).isEqualByComparingTo(new BigDecimal("30.00"));
        });
    }

    @Test
    void givenMultiplePositionsWithSameRubric_whenOneIsUpdated_thenIncludeUnchangedPositionInSnapshot() {
        final List<ManualBillingPosition> positions = new ArrayList<>();
        positions.add(ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00")));
        positions.add(ManualBillingPosition.createNew(2, FeeRubric.HALLMARKING, new BigDecimal("50.00")));
        positions.add(ManualBillingPosition.createNew(3, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("25.00")));
        final ManualBilling manualBilling = ManualBilling.createNew(
                positions, new BigDecimal("175.00"), new BigDecimal("175.00"), Vat.zeroVat());
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .sapSalesOrderId("SAP-123")
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling))))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(
                        positions.getFirst().getId(), new BigDecimal("120.00"))),
                List.of(),
                CAN_ACCESS_ALL,
                true
        );

        handlerUnderTest.process(input);

        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                argumentCaptor.capture(), any(), isNull(), eq(false), eq(true));
        final List<UpdatedPosition> snapshot = argumentCaptor.getValue().getCorrection().getPositionCorrectionSnapshot().updatedPositions();
        assertThat(snapshot).hasSize(2);
        assertThat(snapshot).anySatisfy(position -> {
            assertThat(position.feeRubric()).isEqualTo(FeeRubric.HALLMARKING);
            assertThat(position.previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
            assertThat(position.newAmountWithVat()).isEqualByComparingTo(new BigDecimal("120.00"));
        });
        assertThat(snapshot).anySatisfy(position -> {
            assertThat(position.feeRubric()).isEqualTo(FeeRubric.HALLMARKING);
            assertThat(position.previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("50.00"));
            assertThat(position.newAmountWithVat()).isEqualByComparingTo(new BigDecimal("50.00"));
        });
    }

    @Test
    void givenExistingVatPosition_whenAmountIsSetToZero_thenPersistZeroTotals() {
        final var businessPartner = businessPartnerGenerator.generate();
        final ManualBillingPosition position = ManualBillingCalculationService.calculate(
                1, FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);
        final ManualBilling manualBilling = ManualBillingCalculationService.calculate(List.of(position));
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling))))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(position.getId(), BigDecimal.ZERO)),
                List.of(),
                CAN_ACCESS_ALL,
                true
        );

        handlerUnderTest.process(input);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            final ManualBilling correctedBilling = invoiceRepository.findById(storedInvoice.getId()).orElseThrow()
                    .getManualBilling().orElseThrow();
            assertThat(correctedBilling.getManualBillingPositions().getFirst().getCostNoVat()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(correctedBilling.getManualBillingPositions().getFirst().getCostWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(correctedBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(correctedBilling.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(correctedBilling.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        });
    }

    @Test
    void givenManualInvoiceWithDifferentRubric_whenNewPositionIsAdded_thenSnapshotContainsOnlyNewPosition() {
        final List<ManualBillingPosition> positions = new ArrayList<>();
        positions.add(ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00")));

        final var manualBilling = ManualBilling.createNew(
                positions,
                new BigDecimal("100.00"),
                new BigDecimal("100.00"),
                Vat.zeroVat()
        );

        final var invoiceItem = InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling));
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .sapSalesOrderId("SAP-123")
                .invoiceItems(List.of(invoiceItem))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("40.00"))),
                CAN_ACCESS_ALL,
                true
        );

        handlerUnderTest.process(input);

        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                argumentCaptor.capture(), any(), isNull(), eq(false), eq(true));
        final var snapshots = argumentCaptor.getValue().getCorrection().getPositionCorrectionSnapshot().updatedPositions();

        assertThat(snapshots).hasSize(1);
        assertThat(snapshots.getFirst().previousAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(snapshots.getFirst().newAmountWithVat()).isEqualByComparingTo(new BigDecimal("40.00"));
    }

    @Test
    void givenManualInvoice_whenVersionDoesNotMatch_thenThrowInvoiceVersionConflictException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion() + 99,
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(InvoiceVersionConflictException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @ParameterizedTest
    @EnumSource(value = BillableKind.class, names = "MANUAL", mode = EnumSource.Mode.EXCLUDE)
    void givenInvoiceWithNonManualBillableKind_whenCorrecting_thenThrowCannotCorrectNonManualInvoiceException(
            final BillableKind billableKind) {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(billableKind)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(CannotCorrectNonManualInvoiceException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenInvoiceInRequestedStatus_whenCorrecting_thenThrowCannotCorrectPendingSalesOrderException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.REQUESTED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(CannotCorrectPendingSalesOrderException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenInvoiceInRejectedStatus_whenCorrecting_thenThrowCannotCorrectPendingSalesOrderException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.REJECTED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(CannotCorrectPendingSalesOrderException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenCanceledInvoice_whenCorrecting_thenThrowCannotCorrectCanceledInvoiceException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(CannotCorrectCanceledInvoiceException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenInvoiceWithRequestedCorrection_whenCorrecting_thenThrowCannotCorrectPendingSalesOrderException() {
        final var invoiceItem = InvoiceItemGenerator.generateForManual();
        final var correction = InvoiceCorrection.builder()
                .salesOrderRequestId(UUID.randomUUID())
                .businessId("CORR-1")
                .sapSalesOrderId("SAP-1")
                .status(InvoiceCorrectionStatus.REQUESTED)
                .positionCorrectionSnapshot(new PositionCorrectionSnapshot(List.of()))
                .build();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .correction(correction)
                .invoiceItems(List.of(invoiceItem))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(CannotCorrectPendingSalesOrderException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenInvoiceWithRejectedCorrection_whenCorrecting_thenThrowCannotCorrectPendingSalesOrderException() {
        final var invoiceItem = InvoiceItemGenerator.generateForManual();
        final var correction = InvoiceCorrection.builder()
                .salesOrderRequestId(UUID.randomUUID())
                .businessId("CORR-1")
                .sapSalesOrderId("SAP-1")
                .status(InvoiceCorrectionStatus.REJECTED)
                .positionCorrectionSnapshot(new PositionCorrectionSnapshot(List.of()))
                .build();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .correction(correction)
                .invoiceItems(List.of(invoiceItem))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(CannotCorrectPendingSalesOrderException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenNeEmployee_whenAddingNonHallmarkingRubric_thenThrowFeeRubricNotAllowedForInvoiceException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .office(ControlOffice.CDFC)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.office(ControlOffice.CDFC))))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("10.00"))),
                AuthorizationInfo.asTenant(Tenant.NE),
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(FeeRubricNotAllowedForInvoiceException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenNeEmployee_whenUpdatingNonHallmarkingPosition_thenThrowFeeRubricNotAllowedForInvoiceException() {
        final List<ManualBillingPosition> positions = List.of(
                ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("10.00")));
        final ManualBilling manualBilling = ManualBilling.createNew(
                positions, new BigDecimal("10.00"), new BigDecimal("10.00"), Vat.zeroVat());
        final var invoiceItem = InvoiceItemGenerator.generateForManual(b -> b
                .office(ControlOffice.CDFC)
                .billing(manualBilling));
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .office(ControlOffice.CDFC)
                .invoiceItems(List.of(invoiceItem))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(
                        positions.getFirst().getId(), new BigDecimal("20.00"))),
                List.of(),
                AuthorizationInfo.asTenant(Tenant.NE),
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(FeeRubricNotAllowedForInvoiceException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenPositionAmountIsUnchanged_whenCorrecting_thenThrowConstraintViolationException() {
        final List<ManualBillingPosition> positions = List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("10.00")));
        final ManualBilling manualBilling = ManualBilling.createNew(
                positions, new BigDecimal("10.00"), new BigDecimal("10.00"), Vat.zeroVat());
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling))))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(
                        positions.getFirst().getId(), new BigDecimal("10.00"))),
                List.of(),
                CAN_ACCESS_ALL,
                true
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenUnchangedUpdatedPositionAlongsideChangedPosition_whenCorrecting_thenThrowConstraintViolationException() {
        final var unchangedPosition = ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("10.00"));
        final var changedPosition = ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("20.00"));
        final ManualBilling manualBilling = ManualBilling.createNew(
                List.of(unchangedPosition, changedPosition), new BigDecimal("30.00"), new BigDecimal("30.00"), Vat.zeroVat());
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling))))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(
                        new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(unchangedPosition.getId(), new BigDecimal("10.00")),
                        new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(changedPosition.getId(), new BigDecimal("25.00"))
                ),
                List.of(),
                CAN_ACCESS_ALL,
                true
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenUnchangedUpdatedPositionAlongsideNewPosition_whenCorrecting_thenThrowConstraintViolationException() {
        final var unchangedPosition = ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("10.00"));
        final ManualBilling manualBilling = ManualBilling.createNew(
                List.of(unchangedPosition), new BigDecimal("10.00"), new BigDecimal("10.00"), Vat.zeroVat());
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling))))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(unchangedPosition.getId(), new BigDecimal("10.00"))),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("5.00"))),
                CAN_ACCESS_ALL,
                true
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenDuplicateUpdatedPositionIds_whenCorrecting_thenThrowConstraintViolationException() {
        final var posId = UUID.randomUUID();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(
                        new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(posId, new BigDecimal("10.00")),
                        new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(posId, new BigDecimal("20.00"))
                ),
                List.of(),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenZeroNewPositionAmount_whenCorrecting_thenThrowConstraintViolationException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, BigDecimal.ZERO)),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenNegativePositionAmount_whenCorrecting_thenThrowConstraintViolationException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("-10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenNegativeUpdatedPositionAmount_whenCorrecting_thenThrowConstraintViolationException() {
        final List<ManualBillingPosition> positions = List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("10.00")));
        final ManualBilling manualBilling = ManualBilling.createNew(
                positions, new BigDecimal("10.00"), new BigDecimal("10.00"), Vat.zeroVat());
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling))))));
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(
                        positions.getFirst().getId(), new BigDecimal("-10.00"))),
                List.of(),
                CAN_ACCESS_ALL,
                true
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenNullInvoiceVersion_whenCorrecting_thenThrowConstraintViolationException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                null,
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenNoPositions_whenCorrecting_thenThrowConstraintViolationException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenUnknownInvoiceId_whenCorrecting_thenThrowInvoiceByIdNotFoundException() {
        final UUID nonExistingId = UUID.randomUUID();
        final var input = new CorrectManualInvoiceUseCase.Input(
                nonExistingId,
                0L,
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(InvoiceByIdNotFoundException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenPositionIdNotOnInvoice_whenCorrecting_thenThrowManualBillingPositionNotFoundException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final UUID nonExistingPositionId = UUID.randomUUID();
        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(nonExistingPositionId, new BigDecimal("10.00"))),
                List.of(),
                CAN_ACCESS_ALL,
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ManualBillingPositionNotFoundException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenUserCannotAccessInvoiceTenant_whenCorrecting_thenThrowAccessDeniedException() {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .office(ControlOffice.BAZG)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.office(ControlOffice.BAZG))))));

        final var input = new CorrectManualInvoiceUseCase.Input(
                storedInvoice.getId(),
                storedInvoice.getVersion(),
                List.of(),
                List.of(new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("10.00"))),
                AuthorizationInfo.asTenant(Tenant.NE),
                false
        );

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(publishTransactionalEventsPort);
    }
}
