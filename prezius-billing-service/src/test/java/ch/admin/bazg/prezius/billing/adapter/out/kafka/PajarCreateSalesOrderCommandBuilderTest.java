package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.LanguageCode;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarCreateSalesOrderCommand;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.domainservice.BigDecimalScaleService;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.COND_TYPE;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.CURRENCY;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.DOC_TYPE_CORRECTION;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.DOC_TYPE_INVOICE;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.ITEM_CATEG;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.ITEM_CATEG_STORNO;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_RESPONSIBILITY_MARK;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.PAYMENT_TERM_30_DAYS;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.REF_DOC_CA;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.REQ_QTY;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.SALES_ORG;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RunWith(MockitoJUnitRunner.class)
class PajarCreateSalesOrderCommandBuilderTest {

    private final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    private static final UUID INVOICE_ID = UUID.randomUUID();
    private static final UUID BUSINESS_PARTNER_ID = UUID.randomUUID();
    private static final UUID INTERMEDIARY_BUSINESS_PARTNER_ID = UUID.randomUUID();
    private static final BigDecimal VAT_FACTOR = new BigDecimal("1.081");
    private static final String SALES_DOCUMENT_ID = "0531811852";
    private static final UUID CORRECTION_SALES_ORDER_ID = UUID.randomUUID();
    private static final String CORRECTION_BUSINESS_ID = "261111-PMIC-08-000001";
    private static final String REFERENCED_SAP_SALES_ORDER_ID = "0531811853";
    private static final String SAP_MATERIAL_PREFIX = "000000000";

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void builder_whenCallWithRightParameters_thenCreateCorrectCommand() {
        //arrange
        final HallmarkingBilling hallmarkingBilling = BillingGenerator.generateForHallmarking();
        final AnalysisBilling analysisBilling = BillingGenerator.generateForAnalysis();

        //act
        final PajarCreateSalesOrderCommand command = createCommand(List.of(hallmarkingBilling), List.of(analysisBilling), "CH");

        //assert
        final var payload = command.getPayload();
        final var invoiceRequest = payload.getInvoiceRequest();

        assertThat(invoiceRequest.getOrderPartners().getPartnNumb()).isEqualTo(BUSINESS_PARTNER_ID.toString());
        assertThat(command.getType().getVersion()).isEqualTo("2.5.0");
        assertThat(invoiceRequest.getOrderPartners().getAddrLink()).isNull();
        assertThat(invoiceRequest.getPartnerAddress()).isNull();
        assertThat(invoiceRequest.getOrderPartners().getPartnRole()).isEqualTo("AG");
        assertThat(invoiceRequest.getPartners()).hasSize(3);
        assertThat(invoiceRequest.getPartners().getFirst().getPartnNumb()).isEqualTo(BUSINESS_PARTNER_ID.toString());
        assertThat(invoiceRequest.getPartners().getFirst().getPartnRole()).isEqualTo("AG");
        assertThat(invoiceRequest.getPartners().getFirst().getItmNumber()).isEqualTo("0");
        assertThat(invoiceRequest.getPartners().get(1).getPartnNumb()).isEqualTo(INTERMEDIARY_BUSINESS_PARTNER_ID.toString());
        assertThat(invoiceRequest.getPartners().get(1).getPartnRole()).isEqualTo("RE");
        assertThat(invoiceRequest.getPartners().get(1).getItmNumber()).isEqualTo("0");
        assertThat(invoiceRequest.getPartners().getLast().getPartnNumb()).isEqualTo(INTERMEDIARY_BUSINESS_PARTNER_ID.toString());
        assertThat(invoiceRequest.getPartners().getLast().getPartnRole()).isEqualTo("RG");
        assertThat(invoiceRequest.getPartners().getLast().getItmNumber()).isEqualTo("0");
        assertThat(invoiceRequest.getOrderPartners().getPartnRole()).isEqualTo("AG");
        assertThat(invoiceRequest.getOrderText().getLangu()).isEqualTo(LanguageCode.D);
        assertThat(invoiceRequest.getInvoicingItems()).hasSizeGreaterThanOrEqualTo(1);
        assertThat(invoiceRequest.getOrderHeaderIn().getSalesOrg()).isEqualTo(SALES_ORG);
        assertThat(invoiceRequest.getOrderHeaderIn().getSalesOff()).isEqualTo("KHB8");
        assertThat(invoiceRequest.getOrderHeaderIn().getSalesGrp()).isEqualTo("KH1");
    }

    @Test
    void builder_whenCallWithManualBilling_thenManualBillingPositionsAreAddedAsInvoicingItems() {
        final BigDecimal otherServicesCost = BigDecimal.valueOf(6.0);
        final BigDecimal analysisExpertiseCost = BigDecimal.valueOf(560);
        final BigDecimal shippingCost = BigDecimal.valueOf(60);
        final var manualBilling = BillingGenerator.generateForManual(m ->
                m.manualBillingPositions(List.of(
                        ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_WITH_VAT, otherServicesCost),
                        ManualBillingPosition.createNew(2, FeeRubric.ANALYSIS_AND_EXPERTISE_NO_VAT, analysisExpertiseCost),
                        ManualBillingPosition.createNew(3, FeeRubric.SHIPPING_FEES_WITH_VAT, shippingCost)
                )));

        final var command = createCommandForManual(manualBilling, ControlOffice.BAZG);

        final var invoicingItems = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(invoicingItems).satisfiesExactlyInAnyOrder(
                item -> {
                    assertThat(item.getOrderItemsIn().getMaterial())
                            .isEqualTo(SAP_MATERIAL_PREFIX + FeeRubric.OTHER_SERVICES_WITH_VAT.getMaterialNumber());
                    assertThat(item.getOrderConditionsIn().getCondValue()).isEqualTo(BigDecimalScaleService.scaleTwoDigits(otherServicesCost).toString());
                },
                item -> {
                    assertThat(item.getOrderItemsIn().getMaterial())
                            .isEqualTo(SAP_MATERIAL_PREFIX + FeeRubric.ANALYSIS_AND_EXPERTISE_NO_VAT.getMaterialNumber());
                    assertThat(item.getOrderConditionsIn().getCondValue()).isEqualTo(BigDecimalScaleService.scaleTwoDigits(analysisExpertiseCost).toString());
                },
                item -> {
                    assertThat(item.getOrderItemsIn().getMaterial())
                            .isEqualTo(SAP_MATERIAL_PREFIX + FeeRubric.SHIPPING_FEES_WITH_VAT.getMaterialNumber());
                    assertThat(item.getOrderConditionsIn().getCondValue()).isEqualTo(BigDecimalScaleService.scaleTwoDigits(shippingCost).toString());
                }
        );
    }

    @ParameterizedTest
    @CsvSource({
            "BAZG, KNMH",
            "BIEC, KHF9"
    })
    void givenManualBillingWithControlOffice_whenBuildingCommand_thenSetMatchingSalesOffice(final ControlOffice controlOffice, final String expectedSalesOffice) {
        final var manualBilling = BillingGenerator.generateForManual();

        final var command = createCommandForManual(manualBilling, controlOffice);

        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getSalesOff()).isEqualTo(expectedSalesOffice);
    }

    @Test
    void builder_whenCallWithAnalysisBilling_thenAmountsAreRight() {
        //arrange
        final BigDecimal shippingCost = BigDecimal.valueOf(20);
        final BigDecimal packingCost = BigDecimal.valueOf(80);
        final BigDecimal analysisCost = BigDecimal.valueOf(1080);
        final AnalysisBilling analysisBilling = BillingGenerator.generateForAnalysis(
                b -> b
                        .shippingCosts(shippingCost)
                        .packingCosts(packingCost)
                        .analysisPositions(List.of(
                                billingPositionGenerator.generateForAnalysis(bp -> bp.price(analysisCost))
                        )));

        //act
        final PajarCreateSalesOrderCommand command = createCommand(List.of(), List.of(analysisBilling), "CH");

        //assert
        final List<BigDecimal> amounts = command.getPayload().getInvoiceRequest().getInvoicingItems()
                .stream()
                .map(item -> new BigDecimal(item.getOrderConditionsIn().getCondValue()))
                .toList();

        assertThat(amounts)
                .hasSize(3)
                .contains(
                        BigDecimalScaleService.scaleTwoDigits(shippingCost.multiply(VAT_FACTOR)),
                        BigDecimalScaleService.scaleTwoDigits(packingCost.multiply(VAT_FACTOR)),
                        BigDecimalScaleService.scaleTwoDigits(analysisCost.multiply(VAT_FACTOR)));
    }

    @ParameterizedTest
    @CsvSource({
            "REGISTRATION_RENEWAL_MARK, 000000000531000670, 800",
            "REGISTRATION_RENEWAL_MELTERS_LICENCE, 000000000531000672, 200",
            "PURCHASE_MELTING_GOODS, 000000000531003332, 2000"
    })
    void whenApplicationBillingWithDifferentRubrics_thenSetCorrectMaterialNumberAndCosts(final FeeRubric feeRubric, final String expectedMaterialNumber, final BigDecimal expectedCosts) {
        final ApplicationBilling applicationBilling = BillingGenerator.generateForApplication(b -> b
                .registrationFeeRubric(feeRubric)
                .registrationCosts(expectedCosts));

        final PajarCreateSalesOrderCommand command = createCommandForApplication(applicationBilling, false);

        final var generatedCommandInvoiceItems = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(generatedCommandInvoiceItems).hasSize(1);
        assertThat(generatedCommandInvoiceItems.getFirst().getOrderConditionsIn().getCondValue()).isEqualTo(BigDecimalScaleService.scaleTwoDigits(expectedCosts).toString());
        assertThat(generatedCommandInvoiceItems.getFirst().getOrderItemsIn().getMaterial()).isEqualTo(expectedMaterialNumber);
    }

    @Test
    void whenRegistrationBilling_thenSetSurveillanceMaterialNumberAndCosts() {
        final BigDecimal surveillanceCosts = BigDecimal.valueOf(2000);
        final RegistrationBilling registrationBilling = BillingGenerator.generateForRegistration(b -> b
                .surveillanceFeeRubric(FeeRubric.PURCHASE_MELTING_GOODS)
                .surveillanceCosts(surveillanceCosts));

        final PajarCreateSalesOrderCommand command = createCommandForRegistration(registrationBilling);

        final var generatedCommandInvoiceItems = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(generatedCommandInvoiceItems).hasSize(1);
        assertThat(generatedCommandInvoiceItems.getFirst().getOrderConditionsIn().getCondValue()).isEqualTo(BigDecimalScaleService.scaleTwoDigits(surveillanceCosts).toString());
        assertThat(generatedCommandInvoiceItems.getFirst().getOrderItemsIn().getMaterial()).isEqualTo("000000000531003332");
    }

    @Test
    void builder_whenCallWithApplication_thenAmountsAreRight() {
        //arrange
        final BigDecimal registrationCosts = BigDecimal.valueOf(743);
        final ApplicationBilling applicationBilling = BillingGenerator.generateForApplication(b -> b.registrationCosts(registrationCosts));

        //act
        final PajarCreateSalesOrderCommand command = createCommandForApplication(applicationBilling, false);

        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getDocType()).isEqualTo(DOC_TYPE_INVOICE);
        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getSalesOrg()).isEqualTo(SALES_ORG);
        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getSalesOff()).isEqualTo("KNMH");
        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getSalesGrp()).isEqualTo("KH0");
        assertThat(command.getPayload().getInvoiceRequest().getOrderPartners()).isNull();
        assertThat(command.getPayload().getInvoiceRequest().getPartners()).hasSize(1);
        assertThat(command.getPayload().getInvoiceRequest().getPartners().getFirst().getPartnNumb()).isEqualTo(BUSINESS_PARTNER_ID.toString());
        assertThat(command.getPayload().getInvoiceRequest().getPartners().getFirst().getPartnRole()).isEqualTo("AG");
        assertThat(command.getPayload().getInvoiceRequest().getPartners().getFirst().getItmNumber()).isEqualTo("0");
        assertThat(command.getPayload().getInvoiceRequest().getOrderText().getLangu()).isEqualTo(LanguageCode.D);
        assertThat(command.getPayload().getInvoiceRequest().getOrderText().getTextId()).isNull();
        final var generatedCommandInvoiceItems = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(generatedCommandInvoiceItems).hasSize(1);
        assertThat(generatedCommandInvoiceItems.getFirst().getOrderConditionsIn().getCondValue()).isEqualTo(BigDecimalScaleService.scaleTwoDigits(registrationCosts).toString());
        assertThat(generatedCommandInvoiceItems.getFirst().getOrderItemsIn().getMaterial()).isEqualTo(MATERIAL_RESPONSIBILITY_MARK);
    }

    @ParameterizedTest
    @CsvSource({
            "30, ZB02",
            "60, ZB03",
            "90, ZB27"
    })
    void givenSupportedPaymentDueOffset_whenBuildingCommand_thenSetMatchingPaymentTerm(final int paymentDueDays, final String expectedPaymentTerm) {
        final LocalDateTime creationDate = LocalDateTime.of(2026, 1, 1, 23, 59);
        final ApplicationBilling applicationBilling = BillingGenerator.generateForApplication();

        final PajarCreateSalesOrderCommand command = createCommandForApplication(
                applicationBilling,
                creationDate,
                creationDate.toLocalDate().plusDays(paymentDueDays));

        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getPmnttrms()).isEqualTo(expectedPaymentTerm);
    }

    @Test
    void givenMissingPaymentDueDate_whenBuildingCommand_thenUseDefaultPaymentTerm() {
        final ApplicationBilling applicationBilling = BillingGenerator.generateForApplication();

        final PajarCreateSalesOrderCommand command = createCommandForApplication(applicationBilling, false);

        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getPmnttrms()).isEqualTo(PAYMENT_TERM_30_DAYS);
    }

    @Test
    void givenPaymentDueDateWithoutCreationDate_whenBuildingCommand_thenThrowException() {
        final ApplicationBilling applicationBilling = BillingGenerator.generateForApplication();
        final PajarCreateSalesOrderCommandBuilder commandBuilder = createCommandBuilderForApplication(
                applicationBilling,
                null,
                LocalDate.of(2026, 1, 31));

        assertThrows(IllegalArgumentException.class, commandBuilder::build);
    }

    @ParameterizedTest
    @CsvSource({
            "29",
            "31",
            "45",
            "0",
            "-1"
    })
    void givenUnsupportedPaymentDueOffset_whenBuildingCommand_thenThrowException(final int paymentDueDays) {
        final LocalDateTime creationDate = LocalDateTime.of(2026, 1, 1, 12, 0);
        final ApplicationBilling applicationBilling = BillingGenerator.generateForApplication();
        final PajarCreateSalesOrderCommandBuilder commandBuilder = createCommandBuilderForApplication(
                applicationBilling,
                creationDate,
                creationDate.toLocalDate().plusDays(paymentDueDays));

        assertThrows(IllegalArgumentException.class, commandBuilder::build);
    }

    @Test
    void builder_whenCorrectionWithAmountChange_thenCreateReversalAndReplacementItemsFromSnapshot() {
        final PajarCreateSalesOrderCommand command = createCorrectionCommand(BillableKind.ORDER,
                List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), new BigDecimal("80.00"))));

        final var header = command.getPayload().getInvoiceRequest().getOrderHeaderIn();
        assertThat(header.getDocType()).isEqualTo(DOC_TYPE_CORRECTION);
        assertThat(header.getPurchNoC()).isEqualTo(CORRECTION_BUSINESS_ID);
        assertThat(header.getRefDoc()).isNull();
        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(items).hasSize(2);

        final var reversalItem = items.get(0);
        assertThat(reversalItem.getItmNumber()).isEqualTo(1);
        assertThat(reversalItem.getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG_STORNO);
        assertThat(reversalItem.getOrderConditionsIn().getCondType()).isEqualTo(COND_TYPE);
        assertThat(reversalItem.getOrderConditionsIn().getCondValue()).isEqualTo("-100.00");
        assertThat(reversalItem.getOrderConditionsIn().getCurrency()).isEqualTo(CURRENCY);

        final var replacementItem = items.get(1);
        assertThat(replacementItem.getItmNumber()).isEqualTo(2);
        assertThat(replacementItem.getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG);
        assertThat(replacementItem.getOrderConditionsIn().getCondValue()).isEqualTo("80.00");

        items.forEach(item -> {
            assertThat(item.getOrderItemsIn().getMaterial()).isEqualTo(SAP_MATERIAL_PREFIX + FeeRubric.HALLMARKING.getMaterialNumber());
            assertThat(item.getOrderItemsIn().getPurchNoC()).isEqualTo(CORRECTION_BUSINESS_ID);
            assertThat(item.getOrderItemsIn().getRefDoc()).isEqualTo(REFERENCED_SAP_SALES_ORDER_ID);
            assertThat(item.getOrderItemsIn().getRefDocCa()).isEqualTo(REF_DOC_CA);
            assertThat(item.getOrderSchedulesIn().getReqQty()).isEqualTo(REQ_QTY);
        });
    }

    @Test
    void builder_whenCorrectionWithRemovedPosition_thenCreateReversalAndZeroReplacementWithStornoCategory() {
        final PajarCreateSalesOrderCommand command = createCorrectionCommand(BillableKind.ORDER,
                List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), BigDecimal.ZERO)));

        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(items).hasSize(2);
        assertThat(items.get(0).getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG_STORNO);
        assertThat(items.get(0).getOrderConditionsIn().getCondValue()).isEqualTo("-100.00");
        assertThat(items.get(1).getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG_STORNO);
        assertThat(items.get(1).getOrderConditionsIn()).isNull();
    }

    @Test
    void builder_whenCorrectionWithNewPosition_thenCreateZeroPlaceholderWithGratisCategoryAndNewAmount() {
        final PajarCreateSalesOrderCommand command = createCorrectionCommand(BillableKind.ORDER,
                List.of(new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.ZERO, new BigDecimal("25.00"))));

        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(items).hasSize(2);
        assertThat(items.get(0).getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG);
        assertThat(items.get(0).getOrderConditionsIn()).isNull();
        assertThat(items.get(1).getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG);
        assertThat(items.get(1).getOrderConditionsIn().getCondValue()).isEqualTo("25.00");
    }

    @Test
    void builder_whenCorrectionHasMultiplePositionsOfSameMaterial_thenAggregateAmountsIntoOnePair() {
        final PajarCreateSalesOrderCommand command = createCorrectionCommand(BillableKind.ORDER, List.of(
                new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), new BigDecimal("80.00")),
                new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("50.00"), new BigDecimal("50.00"))));

        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(items).hasSize(2);
        assertThat(items.get(0).getOrderConditionsIn().getCondValue()).isEqualTo("-150.00");
        assertThat(items.get(1).getOrderConditionsIn().getCondValue()).isEqualTo("130.00");
    }

    @Test
    void builder_whenCorrectionHasOffsettingChangesOfSameMaterial_thenKeepPairWithAggregatedAmounts() {
        final PajarCreateSalesOrderCommand command = createCorrectionCommand(BillableKind.ORDER, List.of(
                new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.ZERO, new BigDecimal("100.00"))));

        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(items).hasSize(2);
        assertThat(items.get(0).getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG_STORNO);
        assertThat(items.get(0).getOrderConditionsIn().getCondValue()).isEqualTo("-100.00");
        assertThat(items.get(1).getOrderItemsIn().getItemCateg()).isEqualTo(ITEM_CATEG);
        assertThat(items.get(1).getOrderConditionsIn().getCondValue()).isEqualTo("100.00");
    }

    @Test
    void builder_whenCorrectionOfApplicationInvoice_thenSalesOrderRequestIdIsCorrectionIdAndOrderPartnersAreOmitted() {
        final PajarCreateSalesOrderCommand command = createCorrectionCommand(BillableKind.APPLICATION,
                List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("719.00"), BigDecimal.ZERO)));

        assertThat(command.getPayload().getSalesOrderRequestId()).isEqualTo(CORRECTION_SALES_ORDER_ID.toString());
        assertThat(command.getPayload().getInvoiceRequest().getOrderPartners()).isNull();
    }

    @Test
    void builder_whenCallWithApplicationAndCorrectionIsFalse_thenSalesOrderIdEqualsInvoiceId() {
        //arrange
        final ApplicationBilling applicationBilling = BillingGenerator.generateForApplication(b -> b.registrationCosts(BigDecimal.valueOf(719)));

        //act
        final PajarCreateSalesOrderCommand command = createCommandForApplication(applicationBilling, false);

        //assert
        assertThat(command.getPayload().getSalesOrderRequestId()).isEqualTo(INVOICE_ID.toString());
    }

    @Test
    void givenAllHallmarkingCosts_whenBuildingCommand_thenAggregateTheSharedAmountsByMaterial() {
        final HallmarkingBilling billing = BillingGenerator.generateForHallmarking(b -> b
                .hallmarkingPositions(List.of(
                        billingPositionGenerator.generateForHallmarking(p -> p.price(BigDecimal.TEN)),
                        billingPositionGenerator.generateForHallmarking(p -> p.price(BigDecimal.valueOf(20)))))
                .acceptanceCosts(BigDecimal.ONE)
                .onSiteControlHallmarkingCosts(BigDecimal.TWO)
                .onSiteTransferCosts(BigDecimal.valueOf(3))
                .transferCosts(BigDecimal.valueOf(4))
                .complaintControlCosts(BigDecimal.valueOf(5))
                .additionalContractCosts(BigDecimal.valueOf(6))
                .packingCosts(BigDecimal.valueOf(7))
                .shippingCosts(BigDecimal.valueOf(8)));

        final PajarCreateSalesOrderCommand command = createCommand(List.of(billing), List.of(), "CH");

        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();
        assertThat(items).hasSize(3);
        assertThat(items)
                .filteredOn(item -> item.getOrderConditionsIn() != null)
                .extracting(item -> item.getOrderItemsIn().getMaterial(), item -> item.getOrderConditionsIn().getCondValue())
                .containsExactlyInAnyOrder(
                        tuple(SAP_MATERIAL_PREFIX + FeeRubric.HALLMARKING.getMaterialNumber(), "51.00"),
                        tuple(SAP_MATERIAL_PREFIX + FeeRubric.OTHER_SERVICES_NO_VAT.getMaterialNumber(), "7.00"),
                        tuple(SAP_MATERIAL_PREFIX + FeeRubric.SHIPPING_FEES_NO_VAT.getMaterialNumber(), "8.00"));
    }

    @Test
    void builder_whenRegularInvoice_thenNoRefDocAndNoItemCategForNonZeroAmounts() {
        //arrange
        final HallmarkingBilling hallmarkingBilling = BillingGenerator.generateForHallmarking();

        //act
        final PajarCreateSalesOrderCommand command = createCommand(List.of(hallmarkingBilling), List.of(), "DE");

        //assert
        assertThat(command.getPayload().getInvoiceRequest().getOrderHeaderIn().getDocType()).isEqualTo(DOC_TYPE_INVOICE);
        command.getPayload().getInvoiceRequest().getInvoicingItems().forEach(item -> {
            assertThat(item.getOrderItemsIn().getRefDoc()).isNull();
            assertThat(item.getOrderItemsIn().getRefDocCa()).isNull();
            assertThat(item.getOrderItemsIn().getItemCateg()).isNull();
        });
    }

    @Test
    void builder_whenAnyInvoice_thenOrderTextHasNullTextId() {
        //arrange
        final HallmarkingBilling hallmarkingBilling = BillingGenerator.generateForHallmarking();

        //act
        final PajarCreateSalesOrderCommand command = createCommand(List.of(hallmarkingBilling), List.of(), "DE");

        //assert: both request-level and item-level orderText have textId=null (no text content)
        assertThat(command.getPayload().getInvoiceRequest().getOrderText().getTextId()).isNull();
        command.getPayload().getInvoiceRequest().getInvoicingItems().forEach(item ->
                assertThat(item.getOrderText().getTextId()).isNull());
    }

    @Test
    void builder_whenCalledWithSwitzerland_thenCreateCommandWithVat() {
        //arrange
        final AnalysisBilling billing = BillingGenerator.generateForAnalysis();

        //act
        final PajarCreateSalesOrderCommand command = createCommand(List.of(), List.of(billing), "CH");

        //assert
        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();

        assertThat(items).hasSize(3);
        assertThat(items.stream().map(item -> item.getOrderItemsIn().getMaterial()))
                .allMatch(material -> List.of(InvoicingCreateSalesOrderCommandConstants.MATERIAL_ANALYSIS_WITH_VAT,
                                                    InvoicingCreateSalesOrderCommandConstants.MATERIAL_OTHER_WITH_VAT,
                                                    InvoicingCreateSalesOrderCommandConstants.MATERIAL_SHIPPING_FEES_WITH_VAT).contains(material));
    }

    @Test
    void builder_whenCalledWithoutSwitzerland_thenCreateCommandWithoutVat() {
        //arrange
        final AnalysisBilling billing = BillingGenerator.generateForAnalysis();

        //act
        final PajarCreateSalesOrderCommand command = createCommand(List.of(), List.of(billing), "FR");

        //assert
        final var items = command.getPayload().getInvoiceRequest().getInvoicingItems();

        assertThat(items).hasSize(3);
        assertThat(items.stream().map(item -> item.getOrderItemsIn().getMaterial()))
                .allMatch(material -> List.of(InvoicingCreateSalesOrderCommandConstants.MATERIAL_ANALYSIS_NO_VAT,
                                                    InvoicingCreateSalesOrderCommandConstants.MATERIAL_OTHER_NO_VAT,
                                                    InvoicingCreateSalesOrderCommandConstants.MATERIAL_SHIPPING_FEES_NO_VAT).contains(material));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void givenExternalRecipient_whenBuildingOriginalOrCorrectionCommand_thenIncludeCpdDebtorAndStoredAddress(final boolean correction) {
        final var recipient = ExternalInvoiceRecipient.createNew(
                "Max Muster", "Bahnhofstrasse", "12a", "Bern", "3003", "CH", "de");
        final var invoice = InvoiceGenerator.generate(i -> i
                .businessPartnerId(null)
                .externalRecipient(recipient)
                .office(ControlOffice.BIEC)
                .billableKind(BillableKind.MANUAL)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(CORRECTION_SALES_ORDER_ID)
                        .businessId(CORRECTION_BUSINESS_ID)
                        .referencedSapSalesOrderId(REFERENCED_SAP_SALES_ORDER_ID)
                        .positionCorrectionSnapshot(new PositionCorrectionSnapshot(List.of(
                                new UpdatedPosition(FeeRubric.HALLMARKING,
                                        new BigDecimal("100.00"), new BigDecimal("80.00")))))
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build()));
        ReflectionTestUtils.setField(invoice, "id", INVOICE_ID);
        final var builderUnderTest = PajarCreateSalesOrderCommandBuilder.builder()
                .invoice(invoice)
                .businessPartner(recipient)
                .idempotenceId("cpd-command")
                .controlOffice(ControlOffice.BIEC)
                .manualBilling(BillingGenerator.generateForManual())
                .correction(correction);

        final var command = builderUnderTest.build();

        assertThat(command.getType().getVersion()).isEqualTo("2.5.0");
        final var request = command.getPayload().getInvoiceRequest();
        assertThat(request.getPartners()).singleElement().satisfies(partner -> {
            assertThat(partner.getPartnNumb()).isEqualTo("532600527");
            assertThat(partner.getPartnRole()).isEqualTo("AG");
        });
        assertThat(request.getOrderPartners().getPartnNumb()).isEqualTo("532600527");
        assertThat(request.getOrderPartners().getPartnRole()).isEqualTo("AG");
        assertThat(request.getOrderPartners().getAddrLink()).isEqualTo("1");
        assertThat(request.getPartnerAddress().getAddrNo()).isEqualTo(request.getOrderPartners().getAddrLink());
    }

    private PajarCreateSalesOrderCommand createCommand(final List<HallmarkingBilling> hallmarkingBillings, final List<AnalysisBilling> analysisBillings, final String addressCountry) {
        final var expectedInvoice = InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID.toString())
                .office(ControlOffice.BASC));
        ReflectionTestUtils.setField(expectedInvoice, "id", INVOICE_ID);

        final BusinessPartner businessPartner = businessPartnerGenerator.generate(bp -> bp
                .id(BUSINESS_PARTNER_ID.toString())
                .addressCountry(addressCountry)
                .correspondenceLanguage("de"));

        final BusinessPartner intermediaryBusinessPartner = businessPartnerGenerator.generate(bp -> bp
                .id(INTERMEDIARY_BUSINESS_PARTNER_ID.toString())
                .addressCountry(addressCountry)
                .correspondenceLanguage("fr"));

        //act
        return PajarCreateSalesOrderCommandBuilder.builder()
                                                  .invoice(expectedInvoice)
                                                  .businessPartner(businessPartner)
                                                  .intermediaryBusinessPartner(intermediaryBusinessPartner)
                                                  .idempotenceId("idempotenceId")
                                                  .controlOffice(ControlOffice.BASC)
                                                  .hallmarkingBillings(hallmarkingBillings)
                                                  .analysisBillings(analysisBillings)
                                                  .build();
    }

    private PajarCreateSalesOrderCommand createCorrectionCommand(final BillableKind billableKind, final List<UpdatedPosition> updatedPositions) {
        final var correction = InvoiceCorrection.builder()
                .salesOrderRequestId(CORRECTION_SALES_ORDER_ID)
                .businessId(CORRECTION_BUSINESS_ID)
                .referencedSapSalesOrderId(REFERENCED_SAP_SALES_ORDER_ID)
                .positionCorrectionSnapshot(new PositionCorrectionSnapshot(updatedPositions))
                .status(InvoiceCorrectionStatus.REQUESTED)
                .build();
        final var expectedInvoice = InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID.toString())
                .office(ControlOffice.BASC)
                .billableKind(billableKind)
                .sapSalesOrderId(REFERENCED_SAP_SALES_ORDER_ID)
                .correction(correction));
        ReflectionTestUtils.setField(expectedInvoice, "id", INVOICE_ID);

        final BusinessPartner businessPartner = businessPartnerGenerator.generate(bp -> bp
                .id(BUSINESS_PARTNER_ID.toString())
                .addressCountry("DE")
                .correspondenceLanguage("de"));

        return PajarCreateSalesOrderCommandBuilder.builder()
                                                  .invoice(expectedInvoice)
                                                  .businessPartner(businessPartner)
                                                  .idempotenceId("idempotenceId")
                                                  .controlOffice(ControlOffice.BASC)
                                                  .correction(true)
                                                  .build();
    }

    private PajarCreateSalesOrderCommand createCommandForApplication(final ApplicationBilling applicationBilling, final boolean correction) {
        final var expectedInvoice = InvoiceGenerator.generate(i -> {
            final var builder = i.businessPartnerId(BUSINESS_PARTNER_ID.toString())
                                  .office(ControlOffice.BAZG);
            return correction ? builder.sapSalesOrderId(SALES_DOCUMENT_ID).correctionSalesOrderId(CORRECTION_SALES_ORDER_ID) : builder;
        });
        return createCommandForApplication(expectedInvoice, applicationBilling, correction);
    }

    private PajarCreateSalesOrderCommand createCommandForApplication(
            final ApplicationBilling applicationBilling,
            final LocalDateTime creationDate,
            final LocalDate paymentDueOn) {
        final var expectedInvoice = InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID.toString())
                .office(ControlOffice.BAZG)
                .creationDate(creationDate)
                .paymentDueOn(paymentDueOn));
        return createCommandForApplication(expectedInvoice, applicationBilling, false);
    }

    private PajarCreateSalesOrderCommand createCommandForApplication(
            final Invoice expectedInvoice,
            final ApplicationBilling applicationBilling,
            final boolean correction) {
        return createCommandBuilderForApplication(expectedInvoice, applicationBilling, correction).build();
    }

    private PajarCreateSalesOrderCommandBuilder createCommandBuilderForApplication(
            final ApplicationBilling applicationBilling,
            final LocalDateTime creationDate,
            final LocalDate paymentDueOn) {
        final var expectedInvoice = InvoiceGenerator.generate(i -> i
                .businessPartnerId(BUSINESS_PARTNER_ID.toString())
                .office(ControlOffice.BAZG)
                .creationDate(creationDate)
                .paymentDueOn(paymentDueOn));
        return createCommandBuilderForApplication(expectedInvoice, applicationBilling, false);
    }

    private PajarCreateSalesOrderCommandBuilder createCommandBuilderForApplication(
            final Invoice expectedInvoice,
            final ApplicationBilling applicationBilling,
            final boolean correction) {
        ReflectionTestUtils.setField(expectedInvoice, "id", INVOICE_ID);

        final BusinessPartner businessPartner = businessPartnerGenerator.generate(bp -> bp
                .id(BUSINESS_PARTNER_ID.toString())
                .correspondenceLanguage("de"));

        return PajarCreateSalesOrderCommandBuilder.builder()
                                                  .invoice(expectedInvoice)
                                                  .businessPartner(businessPartner)
                                                  .idempotenceId("idempotenceId")
                                                  .controlOffice(expectedInvoice.getOffice())
                                                  .applicationBilling(applicationBilling)
                                                  .correction(correction);
    }

    private PajarCreateSalesOrderCommand createCommandForRegistration(final RegistrationBilling registrationBilling) {
        final var expectedInvoice = InvoiceGenerator.generate(i ->
                i.businessPartnerId(BUSINESS_PARTNER_ID.toString()).office(ControlOffice.BAZG));
        ReflectionTestUtils.setField(expectedInvoice, "id", INVOICE_ID);

        final BusinessPartner businessPartner = businessPartnerGenerator.generate(bp -> bp
                .id(BUSINESS_PARTNER_ID.toString())
                .correspondenceLanguage("de"));

        return PajarCreateSalesOrderCommandBuilder.builder()
                .invoice(expectedInvoice)
                .businessPartner(businessPartner)
                .idempotenceId("idempotenceId")
                .controlOffice(expectedInvoice.getOffice())
                .registrationBilling(registrationBilling)
                .build();
    }

    private PajarCreateSalesOrderCommand createCommandForManual(final ManualBilling manualBilling, final ControlOffice controlOffice) {
        final var expectedInvoice = InvoiceGenerator.generate(i ->
                i.businessPartnerId(BUSINESS_PARTNER_ID.toString()).office(controlOffice));
        ReflectionTestUtils.setField(expectedInvoice, "id", INVOICE_ID);

        final BusinessPartner businessPartner = businessPartnerGenerator.generate(bp -> bp
                .id(BUSINESS_PARTNER_ID.toString())
                .correspondenceLanguage("fr"));

        return PajarCreateSalesOrderCommandBuilder.builder()
                .invoice(expectedInvoice)
                .businessPartner(businessPartner)
                .idempotenceId("idempotenceId")
                .controlOffice(expectedInvoice.getOffice())
                .manualBilling(manualBilling)
                .build();
    }
}
