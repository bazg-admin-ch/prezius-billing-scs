package ch.admin.bazg.prezius.billing.application.implementation.invoice.report;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase;
import ch.admin.bazg.prezius.billing.application.service.search.InvoiceSearchService;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.valueobjects.InvoiceDetails;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;
import ch.admin.bazg.quadrel.filter.QdFilter;
import ch.admin.bazg.quadrel.filter.QdFilterCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerateInvoiceReportHandlerTest {

    private GenerateInvoiceReportHandler handlerUnderTest;

    @Mock
    private InvoiceSearchService invoiceSearchService;

    private final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @BeforeEach
    void setUp() {
        handlerUnderTest = new GenerateInvoiceReportHandler(invoiceSearchService, new ExecutableBusinessPartnerService());
    }

    @Test
    void whenTwoInvoicesFound_thenReturnSixLineItems() {
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of(new QdFilterCategory("creationDate", List.of("", "2025-01-23T13:37:42.007Z"))));
        final LocalDate now = LocalDate.of(2025, 1, 24);
        final var businessPartner1 = generateBusinessPartner("1000131418", "companyName", "0796784875", "company@mail.ch");
        final var businessPartner2 = generateBusinessPartner("1000131421", "otherCompany", null, null);
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(generateHallmarkingBilling()));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(generateAnalysisBilling()));
        final var invoiceItem3 = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(generateHallmarkingBilling()));
        final var invoice1WithTwoItems = InvoiceGenerator.generate(
                i -> i
                        .sequenceNumber(1)
                        .businessPartnerId(businessPartner1.getId())
                        .intermediaryBusinessPartnerId(null)
                        .invoiceItems(List.of(invoiceItem1, invoiceItem2)));
        final var invoice2WithOneItem = InvoiceGenerator.generate(
                i -> i
                        .sequenceNumber(2)
                        .businessPartnerId(businessPartner2.getId())
                        .intermediaryBusinessPartnerId(null)
                        .invoiceItems(List.of(invoiceItem3)));
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, ""))
                .thenReturn(List.of(
                        new InvoiceDetails(invoice1WithTwoItems, businessPartner1, null),
                        new InvoiceDetails(invoice2WithOneItem, businessPartner2, null)
                                   ));
        final var expectedInvoiceNumber1 = 20240001;
        final var expectedTotalCostsWithoutVatInvoice1 = BigDecimal.valueOf(1220);
        final var expectedInvoiceNumber2 = 20240002;
        final var expectedTotalCostsWithoutVatInvoice2 = BigDecimal.valueOf(561);

        final var fluxResult = handlerUnderTest.generate(qdFilter, authInfo);

        StepVerifier.create(fluxResult)
                    .expectNextMatches(firstItem ->
                        assertInvoiceLineItem(firstItem, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                                              now, expectedInvoiceNumber1, invoice1WithTwoItems.getBusinessId(),
                                              expectedTotalCostsWithoutVatInvoice1, BigDecimal.valueOf(467),
                                              businessPartner1,
                                              businessPartner1.getId(), businessPartner1.getName()
                                             )
                    )
                    .expectNextMatches(secondItem ->
                         assertInvoiceLineItem(secondItem, GenerateInvoiceReportUseCase.LineArticle.PACKING,
                                               now, expectedInvoiceNumber1, invoice1WithTwoItems.getBusinessId(),
                                               expectedTotalCostsWithoutVatInvoice1, BigDecimal.valueOf(105),
                                               businessPartner1,
                                               businessPartner1.getId(), businessPartner1.getName()
                                              )
                    )
                    .expectNextMatches(thirdItem ->
                        assertInvoiceLineItem(thirdItem, GenerateInvoiceReportUseCase.LineArticle.SHIPPING,
                                              now, expectedInvoiceNumber1, invoice1WithTwoItems.getBusinessId(),
                                              expectedTotalCostsWithoutVatInvoice1, BigDecimal.valueOf(46),
                                              businessPartner1,
                                              businessPartner1.getId(), businessPartner1.getName()
                                             )
                    )
                    .expectNextMatches(fourthItem ->
                        assertInvoiceLineItem(fourthItem, GenerateInvoiceReportUseCase.LineArticle.ANALYSIS,
                                              now, expectedInvoiceNumber1, invoice1WithTwoItems.getBusinessId(),
                                              expectedTotalCostsWithoutVatInvoice1, BigDecimal.valueOf(602),
                                              businessPartner1,
                                              businessPartner1.getId(), businessPartner1.getName()
                                             )
                                      )
                    .expectNextMatches(fifthItem ->
                        assertInvoiceLineItem(fifthItem, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                                              now, expectedInvoiceNumber2, invoice2WithOneItem.getBusinessId(),
                                              expectedTotalCostsWithoutVatInvoice2, BigDecimal.valueOf(467),
                                              businessPartner2,
                                              businessPartner2.getId(), businessPartner2.getName()
                                             )
                    )
                    .expectNextMatches(sixthItem ->
                         assertInvoiceLineItem(sixthItem, GenerateInvoiceReportUseCase.LineArticle.PACKING,
                                               now, expectedInvoiceNumber2, invoice2WithOneItem.getBusinessId(),
                                               expectedTotalCostsWithoutVatInvoice2, BigDecimal.valueOf(50),
                                               businessPartner2,
                                               businessPartner2.getId(), businessPartner2.getName()
                                              )
                    )
                    .expectNextMatches(seventhItem ->
                        assertInvoiceLineItem(seventhItem, GenerateInvoiceReportUseCase.LineArticle.SHIPPING,
                                              now, expectedInvoiceNumber2, invoice2WithOneItem.getBusinessId(),
                                              expectedTotalCostsWithoutVatInvoice2, BigDecimal.valueOf(44),
                                              businessPartner2,
                                              businessPartner2.getId(), businessPartner2.getName()
                                             )
                    )
                    .verifyComplete();

    }

    @Test
    void whenInvoiceHasIntermediaryBusinessPartner_thenLineItemsContainIntermediaryBusinessPartner() {
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of(new QdFilterCategory("creationDate", List.of("", "2025-01-23T13:37:42.007Z"))));
        final LocalDate now = LocalDate.of(2025, 1, 24);
        final var businessPartner = generateBusinessPartner("1000131418", "companyName", "0796784875", "company@mail.ch");
        final var intermediaryBusinessPartner = businessPartnerGenerator.generate(ibp -> ibp
                                                                                             .id("1000096367")
                                                                                             .name("interCompanyName")
                                                                                             .addressStreet("interStreet")
                                                                                             .addressNumber("112")
                                                                                             .addressZipCode("4001")
                                                                                             .addressCity("basel")
                                                                                             .addressCountry("switzerland")
                                                                                             .phoneNumber("0791234567")
                                                                                             .email("intercompany@mail.ch")
                                                                                 );
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(generateHallmarkingBilling()));
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .sequenceNumber(3)
                        .businessPartnerId(businessPartner.getId())
                        .intermediaryBusinessPartnerId(intermediaryBusinessPartner.getId())
                        .invoiceItems(List.of(invoiceItem)));
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, ""))
                .thenReturn(List.of(
                        new InvoiceDetails(invoice, businessPartner, intermediaryBusinessPartner)
                                   ));
        final var expectedInvoiceNumber = 20240003;
        final BigDecimal expectedTotalCostsWithoutVat = BigDecimal.valueOf(561);
        final String expectedBusinessPartnerId = "0GJFJAN0GJGACA";
        final String expectedBusinessPartnerName = "interCompanyName / companyName";

        final var fluxResult = handlerUnderTest.generate(qdFilter, authInfo);

        StepVerifier.create(fluxResult)
                    .expectNextMatches(firstItem ->
                        assertInvoiceLineItem(firstItem, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                                              now, expectedInvoiceNumber, invoice.getBusinessId(),
                                              expectedTotalCostsWithoutVat, BigDecimal.valueOf(467),
                                              intermediaryBusinessPartner,
                                              expectedBusinessPartnerId, expectedBusinessPartnerName
                                             )
                    )
                    .expectNextMatches(secondItem ->
                        assertInvoiceLineItem(secondItem, GenerateInvoiceReportUseCase.LineArticle.PACKING,
                                              now, expectedInvoiceNumber, invoice.getBusinessId(),
                                              expectedTotalCostsWithoutVat,  BigDecimal.valueOf(50),
                                              intermediaryBusinessPartner,
                                              expectedBusinessPartnerId, expectedBusinessPartnerName
                                             )
                    )
                    .expectNextMatches(thirdItem ->
                        assertInvoiceLineItem(thirdItem, GenerateInvoiceReportUseCase.LineArticle.SHIPPING,
                                              now, expectedInvoiceNumber, invoice.getBusinessId(),
                                              expectedTotalCostsWithoutVat,  BigDecimal.valueOf(44),
                                              intermediaryBusinessPartner,
                                              expectedBusinessPartnerId, expectedBusinessPartnerName
                                             )
                    )
                    .verifyComplete();

    }

    @Test
    void whenCostsAreZero_thenIgnore() {
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of(new QdFilterCategory("creationDate", List.of("", "2225-01-23T13:37:42.007Z"))));
        final var businessPartner1 = generateBusinessPartner("1000131418", "companyName", "0796784875", "company@mail.ch");
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(
                BillingGenerator.generateForHallmarkingWithCustomTotalCosts(b -> b
                                                                                    .totalCostNoVat(BigDecimal.ZERO)
                                                                                    .packingCosts(BigDecimal.ZERO)
                                                                                    .shippingCosts(BigDecimal.ZERO)
                                                                           )));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(
                BillingGenerator.generateForAnalysisWithCustomTotalCosts(b -> b
                                                                                    .totalCostNoVat(BigDecimal.ZERO)
                                                                                    .packingCosts(BigDecimal.ZERO)
                                                                                    .shippingCosts(BigDecimal.ZERO)
                                                                           )));
        final var invoice =InvoiceGenerator.generate(
                i -> i
                        .sequenceNumber(1)
                        .businessPartnerId(businessPartner1.getId())
                        .intermediaryBusinessPartnerId(null)
                        .invoiceItems(List.of(invoiceItem1, invoiceItem2)));
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, ""))
                .thenReturn(List.of(new InvoiceDetails(invoice, businessPartner1, null)));

        final var fluxResult = handlerUnderTest.generate(qdFilter, authInfo);

        StepVerifier.create(fluxResult)
                .expectNextCount(0)
                    .verifyComplete();

    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "\t", "\n", "Enddate"})
    void whenNoFilterEndDate_thenThrowException(final String endDate) {
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of(new QdFilterCategory("creationDate", List.of("", endDate))));
        final var businessPartner1 = generateBusinessPartner("1000131418", "companyName", "0796784875", "company@mail.ch");
        final var invoiceItem1 = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(generateHallmarkingBilling()));
        final var invoiceItem2 = InvoiceItemGenerator.generateForHallmarking(item -> item.billing(generateAnalysisBilling()));
        final var invoice1WithTwoItems = InvoiceGenerator.generate(
                i -> i
                        .sequenceNumber(1)
                        .businessPartnerId(businessPartner1.getId())
                        .intermediaryBusinessPartnerId(null)
                        .invoiceItems(List.of(invoiceItem1, invoiceItem2)));
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, ""))
                .thenReturn(List.of(
                        new InvoiceDetails(invoice1WithTwoItems, businessPartner1, null)
                ));

        assertThrows(PreziusValidationException.class, () -> handlerUnderTest.generate(qdFilter, authInfo));
    }

    @Test
    void whenManualInvoiceOfTenantNeHasHallmarkingPositions_thenReturnHallmarkingLineWithHallmarkingCosts() {
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of(new QdFilterCategory("creationDate", List.of("", "2025-01-23T13:37:42.007Z"))));
        final LocalDate now = LocalDate.of(2025, 1, 24);
        final var businessPartner = generateBusinessPartner("1000131418", "companyName", "0796784875", "company@mail.ch");
        final var invoice = generateManualInvoice(businessPartner, ControlOffice.CDFC, List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, BigDecimal.valueOf(100)),
                ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_NO_VAT, BigDecimal.valueOf(30)),
                ManualBillingPosition.createNew(3, FeeRubric.HALLMARKING, BigDecimal.valueOf(50))
        ), BigDecimal.valueOf(180));
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, ""))
                .thenReturn(List.of(new InvoiceDetails(invoice, businessPartner, null)));

        final var fluxResult = handlerUnderTest.generate(qdFilter, authInfo);

        StepVerifier.create(fluxResult)
                .expectNextMatches(lineItem ->
                        assertInvoiceLineItem(lineItem, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                                              now, 20240001, invoice.getBusinessId(),
                                              BigDecimal.valueOf(180), BigDecimal.valueOf(150),
                                              businessPartner,
                                              businessPartner.getId(), businessPartner.getName()
                                             )
                )
                .verifyComplete();
    }

    @Test
    void whenManualInvoiceOfTenantNeHasNoHallmarkingPositions_thenIgnore() {
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of(new QdFilterCategory("creationDate", List.of("", "2025-01-23T13:37:42.007Z"))));
        final var businessPartner = generateBusinessPartner("1000131418", "companyName", "0796784875", "company@mail.ch");
        final var invoice = generateManualInvoice(businessPartner, ControlOffice.CDFC, List.of(
                ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_NO_VAT, BigDecimal.valueOf(30))
        ), BigDecimal.valueOf(30));
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, ""))
                .thenReturn(List.of(new InvoiceDetails(invoice, businessPartner, null)));

        final var fluxResult = handlerUnderTest.generate(qdFilter, authInfo);

        StepVerifier.create(fluxResult)
                .expectNextCount(0)
                .verifyComplete();
    }

    @Test
    void whenManualInvoiceOfTenantBazgHasHallmarkingPositions_thenIgnore() {
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of(new QdFilterCategory("creationDate", List.of("", "2025-01-23T13:37:42.007Z"))));
        final var businessPartner = generateBusinessPartner("1000131418", "companyName", "0796784875", "company@mail.ch");
        final var invoice = generateManualInvoice(businessPartner, ControlOffice.BIEC, List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, BigDecimal.valueOf(100))
        ), BigDecimal.valueOf(100));
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, ""))
                .thenReturn(List.of(new InvoiceDetails(invoice, businessPartner, null)));

        final var fluxResult = handlerUnderTest.generate(qdFilter, authInfo);

        StepVerifier.create(fluxResult)
                .expectNextCount(0)
                .verifyComplete();
    }

    private Invoice generateManualInvoice(final BusinessPartner businessPartner,
                                          final ControlOffice office,
                                          final List<ManualBillingPosition> positions,
                                          final BigDecimal totalCostNoVat) {
        final var manualBilling = ManualBilling.createNew(positions, totalCostNoVat, totalCostNoVat, Vat.zeroVat());
        return InvoiceGenerator.generate(i -> i
                .sequenceNumber(1)
                .billableKind(BillableKind.MANUAL)
                .office(office)
                .businessPartnerId(businessPartner.getId())
                .intermediaryBusinessPartnerId(null)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(item -> item.billing(manualBilling)))));
    }

    private boolean assertInvoiceLineItem(
            final GenerateInvoiceReportUseCase.InvoiceLineItemOutput lineItem,
            final GenerateInvoiceReportUseCase.LineArticle lineArticle,
            final LocalDate currentDate,
            final long expectedInvoiceNumber,
            final String expectedInvoiceBusinessId,
            final BigDecimal expectedTotalCostsWithoutVat,
            final BigDecimal expectedLineItemCosts,
            final BusinessPartner expectedBusinessPartner,
            final String expectedBpId,
            final String expectedBpName
            ) {
        assertThat(lineItem.getInvoiceNumber()).isEqualTo(expectedInvoiceNumber);
        assertThat(lineItem.getInvoiceBusinessId()).isEqualTo(expectedInvoiceBusinessId);
        assertThat(lineItem.getDocumentType()).isEqualTo(20);
        assertThat(lineItem.getCurrentDate()).isEqualTo(currentDate);
        assertThat(lineItem.getTotalCostsWithoutVat()).isEqualTo(expectedTotalCostsWithoutVat);
        assertThat(lineItem.getThirdPartyAccountNumber()).isEqualTo("1100");
        assertThat(lineItem.getBusinessPartnerInfo().executingBusinessPartner().getCorrespondenceLanguage())
                .isEqualTo(expectedBusinessPartner.getCorrespondenceLanguage());
        assertThat(lineItem.getDocumentFormat()).isEqualTo(1);
        assertThat(lineItem.getBusinessPartnerInfo().encodedAggregatedId()).isEqualTo(expectedBpId);
        assertThat(lineItem.getBusinessPartnerInfo().aggregatedName()).isEqualTo(expectedBpName);
        assertThat(lineItem.getBusinessPartnerInfo().executingBusinessPartner()).isEqualTo(expectedBusinessPartner);
        assertThat(lineItem.getLineTypeArticle()).isEqualTo(1);
        assertThat(lineItem.getLineArticle()).isEqualTo(lineArticle);
        assertThat(lineItem.getLineQuantity()).isEqualTo(1);
        assertThat(lineItem.getLineItemCosts()).isEqualTo(expectedLineItemCosts);
        assertThat(lineItem.getAutomaticString()).isEqualTo("<AUTO>");

        return true;
    }

    private Billing generateHallmarkingBilling() {
        return BillingGenerator.generateForHallmarking(b -> b
                        .acceptanceCosts(BigDecimal.valueOf(5))
                        .shippingCosts(BigDecimal.valueOf(44))
                        .onSiteControlHallmarkingCosts(BigDecimal.valueOf(100))
                        .onSiteTransferCosts(BigDecimal.valueOf(200))
                        .packingCosts(BigDecimal.valueOf(50))
                        .transferCosts(BigDecimal.valueOf(25))
                        .complaintControlCosts(BigDecimal.valueOf(25))
                        .additionalContractCosts(BigDecimal.valueOf(12))
                        .hallmarkingPositions(List.of(
                                billingPositionGenerator.generateForHallmarking(bp -> bp.price(new BigDecimal(100)))
                                                     )));
    }

    private AnalysisBilling generateAnalysisBilling() {
        return BillingGenerator.generateForAnalysis(
                b -> b
                        .shippingCosts(BigDecimal.valueOf(2))
                        .packingCosts(BigDecimal.valueOf(55))
                        .analysisPositions(List.of(
                                billingPositionGenerator.generateForAnalysis(bp -> bp.price(new BigDecimal(602)))
                                                     )));
    }

    BusinessPartner generateBusinessPartner(final String id, final String name, final String phoneNumber, final String email) {
        return businessPartnerGenerator.generate(
                bp -> bp
                        .id(id)
                        .name(name)
                        .addressStreet("street")
                        .addressNumber("84")
                        .addressZipCode("3084")
                        .addressCity("bern")
                        .addressCountry("switzerland")
                        .phoneNumber(phoneNumber)
                        .email(email)

                                                );
    }

}