package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectCanceledInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectPendingSalesOrderException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.billing.domain.exception.ResendNotAllowedException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.Cleanup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InvoiceTest {

    private final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();
    private static final PositionCorrectionSnapshot SNAPSHOT = new PositionCorrectionSnapshot(
            List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), BigDecimal.ZERO)));

    @Test
    void createNewForApplication_whenValidParams_thenCreateInvoiceItem() {
        final var businessPartnerId = "bpId";
        final var items = List.of(InvoiceItemGenerator.generateForHallmarking());
        final var paymentDueOn = LocalDate.now().plusDays(21);

        final Invoice newInvoice = Invoice.createNewForApplication(
                businessPartnerId,
                items,
                paymentDueOn,
                true);

        assertThat(newInvoice.getId()).isNull();
        assertThat(newInvoice.getBusinessId()).isNotNull();
        assertThat(newInvoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(newInvoice.getBillableKind()).isEqualTo(BillableKind.APPLICATION);
        assertThat(newInvoice.getPaymentTracking()).isEqualTo(Invoice.PaymentTracking.KNOWN);
        assertThat(newInvoice.getCreationDate())
                .isBefore(LocalDateTime.now().plusMinutes(1))
                .isAfter(LocalDateTime.now().minusSeconds(1));
        assertThat(newInvoice.getOffice()).isEqualTo(ControlOffice.BAZG);
        assertThat(newInvoice.getBusinessPartnerId()).isEqualTo(businessPartnerId);
        assertThat(newInvoice.getIntermediaryBusinessPartnerId()).isNull();
        assertThat(newInvoice.getInvoiceItems()).isEqualTo(items);
        assertThat(newInvoice.getSalesOrderCreatedAt()).isNull();
        assertThat(newInvoice.getPaidAt()).isNull();
        assertThat(newInvoice.getCanceledAt()).isNull();
        assertThat(newInvoice.getCancelReason()).isNull();
        assertThat(newInvoice.getPaymentReminderSentAt()).isNull();
        assertThat(newInvoice.getPaymentDueOn()).isEqualTo(paymentDueOn);
        assertThat(newInvoice.isSendPaymentReminder()).isTrue();
        assertThat(newInvoice.getVersion()).isEqualTo(1);
    }

    @Test
    void createNewForApplication_whenCustomPaymentReminderSettings_thenCreateInvoiceWithSettings() {
        final var businessPartnerId = "bpId";
        final var items = List.of(InvoiceItemGenerator.generateForApplication());
        final var paymentDueOn = LocalDate.now().plusDays(30);

        final Invoice newInvoice = Invoice.createNewForApplication(
                businessPartnerId,
                items,
                paymentDueOn,
                false);

        assertThat(newInvoice.getBillableKind()).isEqualTo(BillableKind.APPLICATION);
        assertThat(newInvoice.getPaymentDueOn()).isEqualTo(paymentDueOn);
        assertThat(newInvoice.isSendPaymentReminder()).isFalse();
    }

    @Test
    void givenMidnightCreation_whenCreatingApplicationInvoice_thenKeepPaymentDueOffset() {
        final var businessPartnerId = "bpId";
        final var items = List.of(InvoiceItemGenerator.generateForApplication());
        final LocalDateTime fixedNow = LocalDateTime.of(2025, 1, 1, 23, 59, 59);
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(LocalDateTime::now).thenReturn(fixedNow);

        final Invoice newInvoice = Invoice.createNewForApplication(
                businessPartnerId,
                items,
                90,
                true);

        assertThat(newInvoice.getCreationDate()).isEqualTo(fixedNow);
        assertThat(newInvoice.getPaymentDueOn()).isEqualTo(fixedNow.toLocalDate().plusDays(90));
    }

    @Test
    void givenMidnightCreation_whenCreatingRegistrationInvoice_thenKeepPaymentDueOffset() {
        final var businessPartnerId = "bpId";
        final var items = List.of(InvoiceItemGenerator.generateForRegistration());
        final LocalDateTime fixedNow = LocalDateTime.of(2025, 1, 1, 23, 59, 59);
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(LocalDateTime::now).thenReturn(fixedNow);

        final Invoice newInvoice = Invoice.createNewForRegistration(
                businessPartnerId,
                items,
                30);

        assertThat(newInvoice.getCreationDate()).isEqualTo(fixedNow);
        assertThat(newInvoice.getPaymentDueOn()).isEqualTo(fixedNow.toLocalDate().plusDays(30));
    }

    @Test
    void createNewForManual_whenValidParams_thenCreateInvoice() {
        final var businessPartnerId = "bpId";
        final var items = List.of(InvoiceItemGenerator.generateForHallmarking());

        final Invoice newInvoice = Invoice.createNewForManual(businessPartnerId, items, ControlOffice.BAZG);

        assertThat(newInvoice.getId()).isNull();
        assertThat(newInvoice.getBusinessId()).isNotNull();
        assertThat(newInvoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(newInvoice.getBillableKind()).isEqualTo(BillableKind.MANUAL);
        assertThat(newInvoice.getPaymentTracking()).isEqualTo(Invoice.PaymentTracking.KNOWN);
        assertThat(newInvoice.getCreationDate())
                .isBefore(LocalDateTime.now().plusMinutes(1))
                .isAfter(LocalDateTime.now().minusSeconds(1));
        assertThat(newInvoice.getOffice()).isEqualTo(ControlOffice.BAZG);
        assertThat(newInvoice.getBusinessPartnerId()).isEqualTo(businessPartnerId);
        assertThat(newInvoice.getIntermediaryBusinessPartnerId()).isNull();
        assertThat(newInvoice.getInvoiceItems()).isEqualTo(items);
        assertThat(newInvoice.getSalesOrderCreatedAt()).isNull();
        assertThat(newInvoice.getPaidAt()).isNull();
        assertThat(newInvoice.getCanceledAt()).isNull();
        assertThat(newInvoice.getCancelReason()).isNull();
        assertThat(newInvoice.getPaymentReminderSentAt()).isNull();
        assertThat(newInvoice.getPaymentDueOn()).isEqualTo(LocalDate.now().plusDays(30));
        assertThat(newInvoice.isSendPaymentReminder()).isFalse();
        assertThat(newInvoice.getVersion()).isEqualTo(1);
    }

    @Test
    void createNewForManual_whenExternalRecipient_thenStoreExternalRecipientWithoutBusinessPartnerId() {
        final var externalRecipient = ExternalInvoiceRecipient.createNew(
                "Max Muster", "Bahnhofstrasse", "12a", "Bern", "3003", "CH", "de");

        final Invoice newInvoice = Invoice.createNewForManual(
                externalRecipient, List.of(InvoiceItemGenerator.generateForHallmarking()), ControlOffice.CDFC);

        assertThat(newInvoice.getBusinessPartnerId()).isNull();
        assertThat(newInvoice.getExternalRecipient()).isEqualTo(externalRecipient);
        assertThat(newInvoice.hasExternalRecipient()).isTrue();
    }

    @Test
    void createNewForManual_whenBusinessPartnerRecipient_thenStoreBusinessPartnerIdWithoutExternalRecipient() {
        final var businessPartner = BusinessPartner.builder().id("bpId").build();

        final Invoice newInvoice = Invoice.createNewForManual(
                businessPartner, List.of(InvoiceItemGenerator.generateForHallmarking()), ControlOffice.CDFC);

        assertThat(newInvoice.getBusinessPartnerId()).isEqualTo("bpId");
        assertThat(newInvoice.getExternalRecipient()).isNull();
        assertThat(newInvoice.hasExternalRecipient()).isFalse();
    }

    @Test
    void createNewForManual_whenOfficeIsBiec_thenBusinessIdContainsBiecOfficeCodeAndOfficeIsStored() {
        final var items = List.of(InvoiceItemGenerator.generateForManual());

        final Invoice newInvoice = Invoice.createNewForManual("bpId", items, ControlOffice.BIEC);

        assertThat(newInvoice.getOffice()).isEqualTo(ControlOffice.BIEC);
        assertThat(newInvoice.getTenant()).isEqualTo(Tenant.BAZG);
        assertThat(newInvoice.getBusinessId()).matches("^\\d{6}-PMIS-02-\\d{6}$");
    }

    @Test
    void createNewForManual_whenOfficeIsCdfc_thenInvoiceBelongsToTenantNe() {
        final var items = List.of(InvoiceItemGenerator.generateForManual());

        final Invoice newInvoice = Invoice.createNewForManual("bpId", items, ControlOffice.CDFC);

        assertThat(newInvoice.getOffice()).isEqualTo(ControlOffice.CDFC);
        assertThat(newInvoice.getTenant()).isEqualTo(Tenant.NE);
        assertThat(newInvoice.getBusinessId()).matches("^\\d{6}-PMIS-09-\\d{6}$");
    }

    @Test
    void getManualBillingPositionsByFeeRubric_whenPositionsOfMixedFeeRubrics_thenReturnOnlyMatchingPositions() {
        final var hallmarkingPosition1 = ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, BigDecimal.TEN);
        final var hallmarkingPosition2 = ManualBillingPosition.createNew(2, FeeRubric.HALLMARKING, BigDecimal.ONE);
        final var otherPosition = ManualBillingPosition.createNew(3, FeeRubric.OTHER_SERVICES_WITH_VAT, BigDecimal.valueOf(5));
        final var manualBilling = ManualBilling.createNew(
                List.of(hallmarkingPosition1, otherPosition, hallmarkingPosition2),
                BigDecimal.valueOf(16), BigDecimal.valueOf(16), Vat.zeroVat());
        final var invoice = Invoice.createNewForManual(
                "bpId", List.of(InvoiceItemGenerator.generateForManual(item -> item.billing(manualBilling))), ControlOffice.CDFC);

        assertThat(invoice.getManualBillingPositionsByFeeRubric(FeeRubric.HALLMARKING))
                .containsExactly(hallmarkingPosition1, hallmarkingPosition2);
        assertThat(invoice.getManualBillingPositionsByFeeRubric(FeeRubric.ANALYSIS_AND_EXPERTISE_NO_VAT)).isEmpty();
    }

    @Test
    void createNewForRegistration_whenValidParams_thenCreateInvoiceItem() {
        final var businessPartnerId = "bpId";
        final var items = List.of(InvoiceItemGenerator.generateForRegistration());
        final var paymentDueOn = LocalDate.now().plusDays(30);
        final LocalDateTime fixedNow = LocalDateTime.of(2025, 1, 1, 12, 0, 0);
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(LocalDateTime::now).thenReturn(fixedNow);

        final Invoice newInvoice = Invoice.createNewForRegistration(
                businessPartnerId,
                items,
                paymentDueOn);

        assertThat(newInvoice.getId()).isNull();
        assertThat(newInvoice.getBusinessId()).isNotNull();
        assertThat(newInvoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(newInvoice.getBillableKind()).isEqualTo(BillableKind.REGISTRATION);
        assertThat(newInvoice.getPaymentTracking()).isEqualTo(Invoice.PaymentTracking.KNOWN);
        assertThat(newInvoice.getCreationDate()).isEqualTo(fixedNow);
        assertThat(newInvoice.getOffice()).isEqualTo(ControlOffice.BAZG);
        assertThat(newInvoice.getBusinessPartnerId()).isEqualTo(businessPartnerId);
        assertThat(newInvoice.getIntermediaryBusinessPartnerId()).isNull();
        assertThat(newInvoice.getInvoiceItems()).isEqualTo(items);
        assertThat(newInvoice.getSalesOrderCreatedAt()).isNull();
        assertThat(newInvoice.getPaidAt()).isNull();
        assertThat(newInvoice.getCanceledAt()).isNull();
        assertThat(newInvoice.getCancelReason()).isNull();
        assertThat(newInvoice.getPaymentReminderSentAt()).isNull();
        assertThat(newInvoice.getPaymentDueOn()).isEqualTo(paymentDueOn);
        assertThat(newInvoice.isSendPaymentReminder()).isFalse();
        assertThat(newInvoice.getVersion()).isEqualTo(1);
    }

    @Test
    void createNewForOrder_whenValidParams_thenCreateInvoiceItem() {
        final var businessPartnerId = "bpId";
        final var intermediaryBusinessPartnerId = "ibpId";
        final var controlOffice = ControlOffice.ZEMK;
        final var items = List.of(InvoiceItemGenerator.generateForHallmarking());

        final Invoice newInvoice = Invoice.createNewForOrder(
                true,
                businessPartnerId, intermediaryBusinessPartnerId,
                controlOffice, items);

        assertThat(newInvoice.getId()).isNull();
        assertThat(newInvoice.getBusinessId()).isNotNull();
        assertThat(newInvoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(newInvoice.getBillableKind()).isEqualTo(BillableKind.ORDER);
        assertThat(newInvoice.getPaymentTracking()).isEqualTo(Invoice.PaymentTracking.KNOWN);
        assertThat(newInvoice.getCreationDate())
                .isBefore(LocalDateTime.now().plusMinutes(1))
                .isAfter(LocalDateTime.now().minusSeconds(1));
        assertThat(newInvoice.getOffice()).isEqualTo(controlOffice);
        assertThat(newInvoice.getBusinessPartnerId()).isEqualTo(businessPartnerId);
        assertThat(newInvoice.getIntermediaryBusinessPartnerId()).isEqualTo(intermediaryBusinessPartnerId);
        assertThat(newInvoice.getInvoiceItems()).isEqualTo(items);
        assertThat(newInvoice.getSalesOrderCreatedAt()).isNull();
        assertThat(newInvoice.getPaidAt()).isNull();
        assertThat(newInvoice.getCanceledAt()).isNull();
        assertThat(newInvoice.getCancelReason()).isNull();
        assertThat(newInvoice.getPaymentReminderSentAt()).isNull();
        assertThat(newInvoice.getPaymentDueOn()).isNull();
        assertThat(newInvoice.isSendPaymentReminder()).isFalse();
        assertThat(newInvoice.getVersion()).isEqualTo(1);
    }

    @Test
    void getTotalCostsWithVat_whenInvoiceItemsAvailable_thenReturnTotalCostWithVat() {
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForHallmarkingWithCustomTotalCosts(b -> b.totalCostWithVat(BigDecimal.valueOf(1001)))));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForAnalysisWithCustomTotalCosts(b -> b.totalCostWithVat(BigDecimal.valueOf(782.55)))));
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItem1, invoiceItem2)));

        assertThat(invoice.getTotalCostsWithVat()).isEqualTo(BigDecimal.valueOf(1783.55));
    }

    @Test
    void getTotalCostsWithVat_whenNoInvoiceItemAvailable_thenReturnZero() {
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(null));

        assertThat(invoice.getTotalCostsWithVat()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getTotalCostsNoVat_whenInvoiceItemsAvailable_thenReturnTotalCostWithVat() {
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForAnalysisWithCustomTotalCosts(b -> b.totalCostNoVat(BigDecimal.valueOf(101.51)))));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForAnalysisWithCustomTotalCosts(b -> b.totalCostNoVat(BigDecimal.valueOf(652.84)))));
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItem1, invoiceItem2)));

        assertThat(invoice.getTotalCostsNoVat()).isEqualTo(BigDecimal.valueOf(754.35));
    }

    @Test
    void getTotalCostsNoVat_whenNoInvoiceItemAvailable_thenReturnZero() {
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(null));

        assertThat(invoice.getTotalCostsNoVat()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getTotalShippingCosts_whenInvoiceItemsAvailable_thenReturnTotalCostWithVat() {
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForHallmarking(b -> b.shippingCosts(BigDecimal.valueOf(101.51)))));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForAnalysis(b -> b.shippingCosts(BigDecimal.valueOf(652.84)))));
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItem1, invoiceItem2)));

        assertThat(invoice.getTotalShippingCosts()).isEqualTo(BigDecimal.valueOf(754.35));
    }

    @Test
    void getTotalShippingCosts_whenNoInvoiceItemAvailable_thenReturnZero() {
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(null));

        assertThat(invoice.getTotalShippingCosts()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getTotalPackingCosts_whenInvoiceItemsAvailable_thenReturnTotalCostWithVat() {
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForHallmarking(b -> b.packingCosts(BigDecimal.valueOf(101.51)))));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForAnalysis(b -> b.packingCosts(BigDecimal.valueOf(652.84)))));
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItem1, invoiceItem2)));

        assertThat(invoice.getTotalPackingCosts()).isEqualTo(BigDecimal.valueOf(754.35));
    }

    @Test
    void getTotalPackingCosts_whenNoInvoiceItemAvailable_thenReturnZero() {
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(null));

        assertThat(invoice.getTotalPackingCosts()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getTotalTypeSpecificCostsByType_whenInvoiceItemsAvailable_thenReturnTotalCostWithVat() {
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForHallmarking(
                        b -> b
                                .hallmarkingPositions(List.of())
                                .additionalContractCosts(BigDecimal.ZERO)
                                .transferCosts(BigDecimal.valueOf(2.5))
                                .complaintControlCosts(BigDecimal.ZERO)
                                .onSiteTransferCosts(BigDecimal.ZERO)
                                .onSiteControlHallmarkingCosts(BigDecimal.ZERO)
                                .acceptanceCosts(BigDecimal.valueOf(4))
                                                       )));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForHallmarking(
                        b -> b
                                .hallmarkingPositions(List.of())
                                .additionalContractCosts(BigDecimal.valueOf(4.5))
                                .transferCosts(BigDecimal.ZERO)
                                .complaintControlCosts(BigDecimal.ZERO)
                                .onSiteTransferCosts(BigDecimal.ZERO)
                                .onSiteControlHallmarkingCosts(BigDecimal.valueOf(10.5))
                                .acceptanceCosts(BigDecimal.ZERO)
                                                       )));
        final var invoiceItemAnalysis = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForAnalysis(
                        b -> b
                                .analysisPositions(List.of(billingPositionGenerator.generateForAnalysis(
                                        bp -> bp.price(BigDecimal.valueOf(4.5)))))
                                                       )));
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItem1, invoiceItem2, invoiceItemAnalysis)));

        assertThat(invoice.getTotalTypeSpecificCostsByType(Billing.BillingType.HALLMARKING_ORDER)).isEqualTo(BigDecimal.valueOf(21.5));
    }

    @Test
    void getTotalTypeSpecificCostsByType_whenNoInvoiceItemAvailable_thenReturnZero() {
        final var invoice = InvoiceGenerator.generate(i -> i.invoiceItems(null));

        assertThat(invoice.getTotalTypeSpecificCostsByType(Billing.BillingType.ANALYSIS_ORDER)).isEqualTo(BigDecimal.ZERO);
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {
            "REQUESTED", "SALES_ORDER_CREATED"})
    void recordSalesOrderCreated_whenTransitionAllowed_thenChangeStatusAndSetFields(final InvoiceStatus sourceStatus) {
        final var invoice = InvoiceGenerator.generate(i -> i.status(sourceStatus).externalInvoiceDocumentId(null).sapSalesOrderId(null).salesOrderCreatedAt(null));
        final LocalDateTime fixedNow = LocalDateTime.of(2025, 1, 1, 12, 0, 0);
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(LocalDateTime::now).thenReturn(fixedNow);

        invoice.recordSalesOrderCreated("salesDocumentId_123");

        assertThat(invoice.getSalesDocumentId()).isEqualTo("salesDocumentId_123");
        assertThat(invoice.getSalesOrderCreatedAt()).isEqualTo(fixedNow);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
        assertThat(invoice.getExternalInvoiceId()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {
            "PAID", "CANCELED", "REJECTED"})
    void recordSalesOrderCreated_whenTransitionIsNotAllowed_thenThrowException(final InvoiceStatus sourceStatus) {
        final var invoice = InvoiceGenerator.generate(i -> i.status(sourceStatus).externalInvoiceDocumentId(null).sapSalesOrderId(null).salesOrderCreatedAt(null));

        assertThrows(InvoiceStatusTransitionNotAllowedException.class, () -> invoice.recordSalesOrderCreated("salesDocumentId_123"));
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {
            "REQUESTED", "SALES_ORDER_CREATED"})
    void recordInvoiceUploaded_whenTransitionAllowed_thenChangeStatusAndSetFields(final InvoiceStatus sourceStatus) {
        final var invoice = InvoiceGenerator.generate(i -> i.status(sourceStatus).externalInvoiceDocumentId(null).sapSalesOrderId(null).salesOrderCreatedAt(null));
        final LocalDateTime fixedNow = LocalDateTime.of(2025, 1, 1, 12, 0, 0);
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(LocalDateTime::now).thenReturn(fixedNow);

        invoice.recordInvoiceUploaded("where_are_my_tokens");

        assertThat(invoice.getExternalInvoiceDocumentId()).isEqualTo("where_are_my_tokens");
        assertThat(invoice.getSalesDocumentId()).isNull();
        assertThat(invoice.getSalesOrderCreatedAt()).isEqualTo(fixedNow);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {
            "PAID", "CANCELED"})
    void recordInvoiceUploaded_whenTransitionIsNotAllowed_thenThrowException(final InvoiceStatus sourceStatus) {
        final var invoice = InvoiceGenerator.generate(i -> i.status(sourceStatus).externalInvoiceDocumentId(null).sapSalesOrderId(null).salesOrderCreatedAt(null));

        assertThrows(InvoiceStatusTransitionNotAllowedException.class, () -> invoice.recordInvoiceUploaded("dontcare"));
    }

    @Test
    void cancel_whenCalled_thenSetStatusDateAndReason() {
        final LocalDateTime fixedNow = LocalDateTime.of(2025, 1, 1, 12, 0, 0);
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(LocalDateTime::now).thenReturn(fixedNow);
        final var invoice = InvoiceGenerator.generate(i -> i.status(InvoiceStatus.SALES_ORDER_CREATED).canceledAt(null).cancelReason(null));

        invoice.cancel("my own reason");

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(invoice.getCanceledAt()).isEqualTo(fixedNow);
        assertThat(invoice.getCancelReason()).isEqualTo("my own reason");
    }

    @Test
    void cancel_whenCalled_thenSetCorrectionSalesOrderId() {
        final var invoice = InvoiceGenerator.generate(i -> i.status(InvoiceStatus.SALES_ORDER_CREATED).correctionSalesOrderId(null));

        invoice.cancel("whatever");

        assertThat(invoice.getCorrectionSalesOrderId()).isNotNull();
        assertThat(invoice.getCorrection()).isNotNull();
        assertThat(invoice.getCorrection().getSalesOrderRequestId()).isEqualTo(invoice.getCorrectionSalesOrderId());
    }

    @Test
    void markAsPaid_whenCalled_thenSetStatusAndPaidAt() {
        final LocalDateTime paidAt = LocalDateTime.of(2025, 1, 1, 12, 0, 0);
        final var invoice = InvoiceGenerator.generate(i -> i.status(InvoiceStatus.SALES_ORDER_CREATED).paidAt(null).paymentTracking(Invoice.PaymentTracking.UNKNOWN));

        invoice.markAsPaid(paidAt);

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(invoice.getPaidAt()).isEqualTo(paidAt);
        assertThat(invoice.getPaymentTracking()).isEqualTo(Invoice.PaymentTracking.KNOWN);
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {"REQUESTED"})
    void givenInvoiceInRequestedStatus_whenRecordSalesOrderRejected_thenStatusIsRejected(final InvoiceStatus sourceStatus) {
        final var invoice = InvoiceGenerator.generate(i -> i.status(sourceStatus));

        invoice.recordSalesOrderRejected();

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.REJECTED);
        assertThat(invoice.isRejected()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {"SALES_ORDER_CREATED", "PAID", "CANCELED", "REJECTED"})
    void givenInvoiceInNonPendingStatus_whenRecordSalesOrderRejected_thenThrowTransitionNotAllowed(final InvoiceStatus sourceStatus) {
        final var invoice = InvoiceGenerator.generate(i -> i.status(sourceStatus));

        assertThrows(InvoiceStatusTransitionNotAllowedException.class, invoice::recordSalesOrderRejected);
        assertThat(invoice.getStatus()).isEqualTo(sourceStatus);
    }

    @Test
    void givenRejectedInvoice_whenCancel_thenCancelWithoutCorrection() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.REJECTED)
                .sapSalesOrderId(null)
                .correction(null)
                .correctionSalesOrderId(null)
                .canceledAt(null)
                .cancelReason(null));

        invoice.cancel("Payment due date has passed");

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(invoice.getCanceledAt()).isNotNull();
        assertThat(invoice.getCancelReason()).isEqualTo("Payment due date has passed");
        assertThat(invoice.getCorrection()).isNull();
        assertThat(invoice.getCorrectionSalesOrderId()).isNull();
    }

    @Test
    void givenRejectedInvoice_whenCorrect_thenThrowCannotCorrectPendingSalesOrderException() {
        final var invoice = InvoiceGenerator.generate(i -> i.status(InvoiceStatus.REJECTED));
        final var snapshot = new PositionCorrectionSnapshot(List.of());

        assertThrows(CannotCorrectPendingSalesOrderException.class, () -> invoice.correct(snapshot));
    }

    @Test
    void givenInvoiceInRequestedStatus_whenCancel_thenThrowCannotCorrectPendingSalesOrderException() {
        final var invoice = InvoiceGenerator.generate(i -> i.status(InvoiceStatus.REQUESTED));

        assertThrows(CannotCorrectPendingSalesOrderException.class, () -> invoice.cancel("reason"));
    }

    @Test
    void givenInvoiceWithNoCorrection_whenRecordCorrectionSalesOrderCreated_thenDoNotRecord() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(null));

        invoice.recordCorrectionSalesOrderCreated("SAP-CORR-123");

        assertThat(invoice.getCorrection()).isNull();
    }

    @Test
    void givenInvoiceWithEmptyCorrectionEmbeddable_whenRecordCorrectionSalesOrderCreated_thenDoNotRecord() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(new InvoiceCorrection()));

        invoice.recordCorrectionSalesOrderCreated("SAP-CORR-123");

        assertThat(invoice.getCorrection().getStatus()).isNull();
        assertThat(invoice.getCorrection().getSapSalesOrderId()).isNull();
    }

    @Test
    void givenInvoiceWithNoCorrection_whenRecordCorrectionSalesOrderRejected_thenDoNotRecord() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(null));

        invoice.recordCorrectionSalesOrderRejected();

        assertThat(invoice.getCorrection()).isNull();
    }

    @Test
    void givenInvoiceWithEmptyCorrectionEmbeddable_whenRecordCorrectionSalesOrderRejected_thenDoNotRecord() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(new InvoiceCorrection()));

        invoice.recordCorrectionSalesOrderRejected();

        assertThat(invoice.getCorrection().getStatus()).isNull();
    }

    @Test
    void getCorrectionSalesOrderId_whenCorrectionExists_thenReturnFromCorrection() {
        final UUID correctionRequestId = UUID.randomUUID();
        final var invoice = InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.createNew(correctionRequestId))
                .correctionSalesOrderId(UUID.randomUUID()));

        assertThat(invoice.getCorrectionSalesOrderId()).isEqualTo(correctionRequestId);
    }

    @Test
    void getCorrectionSalesOrderId_whenCorrectionIsNull_thenReturnLegacyId() {
        final UUID legacyId = UUID.randomUUID();
        final var invoice = InvoiceGenerator.generate(i -> i
                .correction(null)
                .correctionSalesOrderId(legacyId));

        assertThat(invoice.getCorrectionSalesOrderId()).isEqualTo(legacyId);
    }

    @Test
    void givenInvoiceWithEmptyCorrectionEmbeddable_whenCancel_thenCreateCorrection() {
        final InvoiceCorrection emptyCorrection = new InvoiceCorrection();
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .correctionSalesOrderId(null)
                .correction(emptyCorrection));

        invoice.cancel("cancel test");

        assertThat(invoice.getCorrection()).isNotNull();
        assertThat(invoice.getCorrection().getSalesOrderRequestId()).isNotNull();
        assertThat(invoice.getCorrectionSalesOrderId()).isEqualTo(invoice.getCorrection().getSalesOrderRequestId());
    }

    @Test
    void givenInvoiceInCanceledStatus_whenCancel_thenThrowCannotCorrectCanceledInvoiceException() {
        final var invoice = InvoiceGenerator.generate(i -> i.status(InvoiceStatus.CANCELED));

        assertThrows(CannotCorrectCanceledInvoiceException.class, () -> invoice.cancel("reason"));
    }

    @Test
    void givenInvoiceWithCorrectionInRequestedStatus_whenCancel_thenThrowCannotCorrectPendingSalesOrderException() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build()));

        assertThrows(CannotCorrectPendingSalesOrderException.class, () -> invoice.cancel("reason"));
    }

    @Test
    void givenInvoiceWithCorrectionInRejectedStatus_whenCancel_thenThrowCannotCorrectPendingSalesOrderException() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.REJECTED)
                        .build()));

        assertThrows(CannotCorrectPendingSalesOrderException.class, () -> invoice.cancel("reason"));
    }

    @Test
    void givenInvoiceInSalesOrderCreated_whenCancel_thenCorrectionCreatedWithRequestedStatusAndZeroedSnapshot() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .sapSalesOrderId("DOC-001"));

        invoice.cancel("data error");

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        final InvoiceCorrection correction = invoice.getCorrection();
        assertThat(correction).isNotNull();
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
        assertThat(correction.getBusinessId()).matches("\\d{6}-PMIC-\\d{2}-\\d{6}");
        assertThat(correction.getReferencedSapSalesOrderId()).isEqualTo("DOC-001");
        assertThat(correction.getSalesOrderRequestId()).isEqualTo(invoice.getCorrectionSalesOrderId());
        assertThat(correction.getPositionCorrectionSnapshot()).isNotNull();
    }

    @Test
    void givenInvoiceWithPriorCorrectionInSalesOrderCreated_whenCorrect_thenChainReferencedSapSalesOrderId() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .sapSalesOrderId("DOC-001")
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.SALES_ORDER_CREATED)
                        .sapSalesOrderId("CORR-DOC-002")
                        .build()));

        final PositionCorrectionSnapshot snapshot = new PositionCorrectionSnapshot(List.of(
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.TEN, BigDecimal.ZERO)
        ));
        invoice.correct(snapshot);

        final InvoiceCorrection correction = invoice.getCorrection();
        assertThat(correction).isNotNull();
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
        assertThat(correction.getReferencedSapSalesOrderId()).isEqualTo("CORR-DOC-002");
    }

    @Test
    void givenCorrectionInRequested_whenRecordCorrectionSalesOrderCreated_thenTransitionToSalesOrderCreated() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .referencedSapSalesOrderId("DOC-001")
                        .build()));

        invoice.recordCorrectionSalesOrderCreated("CORR-DOC-003");

        final InvoiceCorrection correction = invoice.getCorrection();
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.SALES_ORDER_CREATED);
        assertThat(correction.getSapSalesOrderId()).isEqualTo("CORR-DOC-003");
        assertThat(correction.getSalesOrderCreatedAt()).isNotNull();
    }

    @Test
    void givenCorrectionInRejected_whenRecordCorrectionSalesOrderCreated_thenRecoverToSalesOrderCreated() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.REJECTED)
                        .referencedSapSalesOrderId("DOC-001")
                        .build()));

        invoice.recordCorrectionSalesOrderCreated("CORR-DOC-004");

        final InvoiceCorrection correction = invoice.getCorrection();
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.SALES_ORDER_CREATED);
        assertThat(correction.getSapSalesOrderId()).isEqualTo("CORR-DOC-004");
    }

    @Test
    void givenCorrectionInRequested_whenRecordCorrectionSalesOrderRejected_thenTransitionToRejectedAndKeepReferencedSapSalesOrderId() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .referencedSapSalesOrderId("DOC-001")
                        .build()));

        invoice.recordCorrectionSalesOrderRejected();

        final InvoiceCorrection correction = invoice.getCorrection();
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.REJECTED);
        assertThat(correction.getReferencedSapSalesOrderId()).isEqualTo("DOC-001");
    }

    @Test
    void givenCorrectionInRejected_whenRetryCorrectionSalesOrder_thenTransitionToRequestedAndKeepCorrectionIdentifiers() {
        final UUID salesOrderRequestId = UUID.randomUUID();
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(salesOrderRequestId)
                        .businessId("261111-PMIC-08-000001")
                        .referencedSapSalesOrderId("DOC-001")
                        .positionCorrectionSnapshot(SNAPSHOT)
                        .status(InvoiceCorrectionStatus.REJECTED)
                        .build()));

        invoice.retryCorrectionSalesOrder();

        final InvoiceCorrection correction = invoice.getCorrection();
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
        assertThat(correction.getSalesOrderRequestId()).isEqualTo(salesOrderRequestId);
        assertThat(correction.getBusinessId()).isEqualTo("261111-PMIC-08-000001");
        assertThat(correction.getReferencedSapSalesOrderId()).isEqualTo("DOC-001");
        assertThat(correction.getPositionCorrectionSnapshot()).isEqualTo(SNAPSHOT);
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceCorrectionStatus.class, names = {"REQUESTED", "SALES_ORDER_CREATED"})
    void givenCorrectionNotRejected_whenRetryCorrectionSalesOrder_thenThrowResendNotAllowedException(final InvoiceCorrectionStatus status) {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId("261111-PMIC-08-000001")
                        .referencedSapSalesOrderId("DOC-001")
                        .positionCorrectionSnapshot(SNAPSHOT)
                        .status(status)
                        .build()));

        assertThrows(ResendNotAllowedException.class, invoice::retryCorrectionSalesOrder);
        assertThat(invoice.getCorrection().getStatus()).isEqualTo(status);
    }

    @Test
    void givenRejectedCorrectionWithoutPositionSnapshot_whenRetryCorrectionSalesOrder_thenThrowResendNotAllowedException() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId("261111-PMIC-08-000001")
                        .status(InvoiceCorrectionStatus.REJECTED)
                        .build()));

        assertThrows(ResendNotAllowedException.class, invoice::retryCorrectionSalesOrder);
    }

    @Test
    void givenLegacyCancelledInvoiceWithoutCorrection_whenRetryCorrectionSalesOrder_thenThrowResendNotAllowedException() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(null));

        assertThrows(ResendNotAllowedException.class, invoice::retryCorrectionSalesOrder);
    }

    @Test
    void givenRejectedInvoice_whenRetrySalesOrder_thenTransitionToRequested() {
        final var invoice = InvoiceGenerator.generate(i -> i.status(InvoiceStatus.REJECTED));

        invoice.retrySalesOrder();

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceStatus.class, names = {"REQUESTED", "SALES_ORDER_CREATED", "PAID", "CANCELED"})
    void givenInvoiceNotRejected_whenRetrySalesOrder_thenThrowResendNotAllowedException(final InvoiceStatus status) {
        final var invoice = InvoiceGenerator.generate(i -> i.status(status));

        assertThrows(ResendNotAllowedException.class, invoice::retrySalesOrder);
        assertThat(invoice.getStatus()).isEqualTo(status);
    }

    @Test
    void givenCanceledInvoiceWithoutCorrection_whenIsCorrectionOrCanceled_thenReturnTrue() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(null));

        assertThat(invoice.isCorrectionOrCanceled()).isTrue();
    }

    @Test
    void givenPaidInvoiceWithoutCorrection_whenIsCorrectionOrCanceled_thenReturnFalse() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.PAID)
                .correction(null));

        assertThat(invoice.isCorrectionOrCanceled()).isFalse();
    }

    @Test
    void givenCorrectionWithoutRequestId_whenGetCorrectionSalesOrderId_thenFallbackToLegacyId() {
        final UUID legacyId = UUID.randomUUID();
        final var invoice = InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .salesOrderRequestId(null)
                        .build())
                .correctionSalesOrderId(legacyId));

        assertThat(invoice.getCorrectionSalesOrderId()).isEqualTo(legacyId);
    }

    @Test
    void givenPriorCorrectionWithoutSapSalesOrderId_whenCorrect_thenFallbackToInvoiceSapSalesOrderId() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .sapSalesOrderId("DOC-001")
                .correction(InvoiceCorrection.builder()
                        .status(InvoiceCorrectionStatus.SALES_ORDER_CREATED)
                        .sapSalesOrderId(null)
                        .build()));

        invoice.correct(new PositionCorrectionSnapshot(List.of(
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.TEN, BigDecimal.ZERO)
        )));

        assertThat(invoice.getCorrection().getReferencedSapSalesOrderId()).isEqualTo("DOC-001");
    }

    @Test
    void hasRequestedCorrection_whenRequestedOrNotRequested_thenReturnExpectedBoolean() {
        final var withoutCorrection = InvoiceGenerator.generate(i -> i.correction(null));
        final var withRequested = InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.builder().status(InvoiceCorrectionStatus.REQUESTED).build()));
        final var withCreated = InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.builder().status(InvoiceCorrectionStatus.SALES_ORDER_CREATED).build()));

        assertThat(withoutCorrection.hasRequestedCorrection()).isFalse();
        assertThat(withRequested.hasRequestedCorrection()).isTrue();
        assertThat(withCreated.hasRequestedCorrection()).isFalse();
    }

}
