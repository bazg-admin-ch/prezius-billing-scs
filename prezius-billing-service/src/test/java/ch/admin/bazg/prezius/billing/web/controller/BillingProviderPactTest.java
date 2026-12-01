package ch.admin.bazg.prezius.billing.web.controller;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.AllowOverridePactUrl;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceRepository;
import ch.admin.bazg.prezius.billing.application.ports.out.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBillingPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.valueobjects.ControlOfficeGroup;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import ch.admin.bit.jeap.security.test.jws.JwsBuilder;
import ch.admin.bit.jeap.security.test.resource.configuration.JeapOAuth2IntegrationTestResourceConfiguration;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_DATAHUB;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_JEAPRESTCLIENT;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_JOB_SCHEDULERS;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_KAFKA;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_MESSAGESENDER;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_NOTIFICATION;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.TEST;
import static ch.admin.bazg.prezius.billing.domain.persisted.Vat.STANDARD_VAT;
import static org.mockito.Mockito.when;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {
                "jeap.security.oauth2.resourceserver.authorization-server.issuer=" + JwsBuilder.DEFAULT_ISSUER,
                "jeap.security.oauth2.resourceserver.authorization-server.jwk-set-uri=http://localhost:8080/prezius-billing/.well-known/jwks.json"
        }
)
@Import({JeapOAuth2IntegrationTestResourceConfiguration.class})
@ActiveProfiles({TEST, MOCK_MESSAGESENDER, MOCK_JEAPRESTCLIENT, MOCK_JOB_SCHEDULERS, MOCK_KAFKA, MOCK_DATAHUB, MOCK_NOTIFICATION})
@Provider("bazg-prezius-billing-scs")
@PactBroker(providerBranch = "master")
@AllowOverridePactUrl // Allow externally specified pact url to override other consumer version selectors.
@TestExecutionListeners(value = {TrustStorePropertyListener.class}, mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
class BillingProviderPactTest {

    @MockitoBean
    private InvoiceRepository invoiceRepository;
    @MockitoBean
    private GetBusinessPartnersRemotePort getBusinessPartnersRemotePort;
    @MockitoBean
    private GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    @MockitoBean
    private StoreBusinessPartnersPort storeBusinessPartnersPort;
    @MockitoBean
    private GetBillingPort getBillingPort;
    @MockitoBean
    private GetHallmarkingFeePort getHallmarkingFeePort;
    @MockitoBean
    private StoreHallmarkingFeePort storeHallmarkingFeePort;
    @MockitoBean
    private GetAnalysisFeePort getAnalysisFeePort;
    @MockitoBean
    private StoreAnalysisFeePort storeAnalysisFeePort;

    @Autowired
    private InvoiceGenerator invoiceGenerator;
    @Autowired
    private FeeGenerator feeGenerator;
    @Autowired
    private BillingPositionGenerator billingPositionGenerator;

    @BeforeEach
    void setUp(final PactVerificationContext context) {
        // If there are no pacts there will be no context.
        if (context != null) {
            context.setTarget(new HttpTestTarget("localhost", 8080, "/"));
        }
    }

    // This will verify this provider against all the pacts defined in the pact broker for this provider
    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void testPacts(final PactVerificationContext context) {
        // If there are no pacts there will be no context.
        if (context != null) {
            context.verifyInteraction();
        }
    }

    @State("A billing for hallmarking order d4a3ecb9-695c-4822-8e21-157a620ead0e is present")
    void getHallmarkingBilling() {
        final UUID orderId = UUID.fromString("d4a3ecb9-695c-4822-8e21-157a620ead0e");
        final String orderBusinessId = "240513-PMHM-03-079352";
        final HallmarkingFee fee = feeGenerator.generateForHallmarking(f -> f.orderId(orderId));
        final HallmarkingBilling hallmarkingBilling = BillingGenerator.generateForHallmarking(
                b -> b
                        .hallmarkingPositions(List.of(
                                billingPositionGenerator.generateForHallmarking(p -> p.id(UUID.fromString("9118bf87-af39-461b-b2a7-11b8562dcab7")))))
                        .acceptanceCosts(BigDecimal.valueOf(2.00))
                        .shippingCosts(BigDecimal.valueOf(3.00))
                        .transferCosts(BigDecimal.valueOf(3.40))
                        .additionalContractCosts(BigDecimal.valueOf(4.70))
                        .onSiteControlHallmarkingCosts(BigDecimal.valueOf(5.70))
                        .onSiteTransferCosts(BigDecimal.valueOf(6.40))
                        .packingCosts(BigDecimal.valueOf(8.70))
                        .complaintControlCosts(BigDecimal.valueOf(9.70))
                        .vat(new Vat(BigDecimal.valueOf(10.00), STANDARD_VAT, STANDARD_VAT))
                        .totalCostNoVat(BigDecimal.valueOf(90.00))
                        .totalCostWithVat(BigDecimal.valueOf(98.10)));

        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .billableId(orderId)
                        .billableBusinessId(orderBusinessId)
                        .billing(hallmarkingBilling)
                        .invoice(null)
                        .office(ControlOffice.BIEC)
                        .businessPartnerId("12345678"));

        hallmarkingBilling.updateInvoiceItem(invoiceItem);

        when(getHallmarkingFeePort.getByOrderId(orderId)).thenReturn(Optional.of(fee));
        when(getBillingPort.getHallmarkingBillingByBillableId(orderId)).thenReturn(Optional.of(hallmarkingBilling));
    }

    @State("A finalized billing for analysis order 83c9d176-ecf2-497c-8f87-1c557741fe01 is present")
    void getFinalizedAnalysisBilling() {
        final UUID orderId = UUID.fromString("83c9d176-ecf2-497c-8f87-1c557741fe01");
        final String orderBusinessId = "250129-PMAN-09-828992";
        final Vat vat = new Vat(new BigDecimal("1982.5"), STANDARD_VAT, new BigDecimal("160.58"));
        final AnalysisBillingPosition analysisBillingPosition1 = billingPositionGenerator.generateForAnalysis(bp -> bp
                .id(UUID.fromString("9118bf87-af39-461b-b2a7-11b8562dcab7"))
                .positionNumber(1)
                .price(new BigDecimal("980"))
                .description("desc"));
        final AnalysisBillingPosition analysisBillingPosition2 = billingPositionGenerator.generateForAnalysis(bp -> bp
                .id(UUID.fromString("223d1bcf-0f67-43f9-a0c6-7507c4edfc36"))
                .positionNumber(2)
                .price(new BigDecimal("980"))
                .description("desc"));
        final AnalysisBilling analysisBilling = BillingGenerator.generateForAnalysis(a -> a
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .analysisOption(AnalysisOption.FUSED_LEAD_PATH)
                .arbitraryAnalysisNeeded(true)
                .metals(List.of(Metal.GOLD, Metal.PLATINUM))
                .totalCostNoVat(new BigDecimal("2000.4"))
                .totalCostWithVat(new BigDecimal("2160.98"))
                .vat(vat)
                .analysisPositions(List.of(analysisBillingPosition1, analysisBillingPosition2))
                .shippingCosts(new BigDecimal("17.9"))
                .packingCosts(new BigDecimal("22.5")));
        final AnalysisFee analysisFee = AnalysisFee.createNew(orderBusinessId, orderId, ControlOffice.CDFC);
        analysisFee.updatePackingFeeHours(new BigDecimal("0.25"));

        final InvoiceItem invoiceItem = InvoiceItemGenerator.generateForHallmarking(i -> i
                .billableId(orderId)
                .billableBusinessId(orderBusinessId)
                .billing(analysisBilling)
                .invoice(null)
                .office(ControlOffice.CDFC)
                .businessPartnerId("12345678"));
        analysisBilling.updateInvoiceItem(invoiceItem);

        when(getBillingPort.getAnalysisBillingByBillableId(orderId)).thenReturn(Optional.of(analysisBilling));
        when(getAnalysisFeePort.getByOrderIdWithFetchedPositionFees(orderId)).thenReturn(Optional.of(analysisFee));
    }

    @State("An invoice with id 02649b66-753d-442b-9ebe-c0a56bb9e1a9 is present")
    void getInvoice() throws IllegalAccessException {
        final UUID invoiceId = UUID.fromString("02649b66-753d-442b-9ebe-c0a56bb9e1a9");
        final UUID itemId = UUID.fromString("02649b66-755d-442b-9ebe-c0a56bb9e1a3");
        final String billableBusinessId = "240513-PMHM-03-079352";
        final String invoiceBusinessId = "240515-PMIG-04-243690";
        final String businessPartnerId = "1000131417";
        final String intermediaryBusinessPartnerId = "1000131412";
        final LocalDateTime creationDate = LocalDateTime.of(2024, 4, 10, 14, 0);

        final InvoiceItem item = InvoiceItemGenerator.generateForHallmarking(invoiceItem -> invoiceItem.createdAt(creationDate).id(itemId).billableBusinessId(billableBusinessId));

        final Invoice generatedInvoice = this.invoiceGenerator.generate(invoice -> invoice
            .businessId(invoiceBusinessId)
            .creationDate(creationDate)
            .office(ControlOffice.BASC)
            .businessPartnerId(businessPartnerId)
            .intermediaryBusinessPartnerId(intermediaryBusinessPartnerId)
            .invoiceItems(List.of(item))
        );
        FieldUtils.writeField(generatedInvoice, "id", invoiceId, true);

        when(this.invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(generatedInvoice));
        when(this.getBusinessPartnersLocalPort.getById(businessPartnerId)).thenReturn(Optional.of(createBusinessPartnerCompany(businessPartnerId, "Baumet AG")));
        when(this.getBusinessPartnersLocalPort.getById(intermediaryBusinessPartnerId)).thenReturn(Optional.of(createBusinessPartnerCompany(intermediaryBusinessPartnerId, "Altersheim Mels")));
    }

    @State("An invoice for an analysis order with id 4dfe3112-7a77-423d-adef-bd2f67948de8 is present")
    void getInvoiceForAnalysisOrder() throws IllegalAccessException {
        final UUID invoiceId = UUID.fromString("4dfe3112-7a77-423d-adef-bd2f67948de8");
        final UUID itemId = UUID.fromString("44eebdbc-e69b-42bf-a7b5-e9b0362ebf16");
        final String orderBusinessId = "250129-PMAN-09-828992";
        final String invoiceBusinessId = "250130-PMIG-05-243691";
        final String businessPartnerId = "1000131419";
        final String intermediaryBusinessPartnerId = "1000131413";
        final LocalDateTime creationDate = LocalDateTime.of(2024, 5, 15, 10, 30);

        final InvoiceItem item = InvoiceItemGenerator.generateForAnalysis(invoiceItem -> invoiceItem.createdAt(creationDate));
        FieldUtils.writeField(item, "id", itemId, true);
        FieldUtils.writeField(item, "orderBusinessId", orderBusinessId, true);

        final Invoice generatedInvoice = this.invoiceGenerator.generate(invoice -> invoice
                                                                                .businessId(invoiceBusinessId)
                                                                                .creationDate(creationDate)
                                                                                .office(ControlOffice.CDFC)
                                                                                .businessPartnerId(businessPartnerId)
                                                                                .intermediaryBusinessPartnerId(intermediaryBusinessPartnerId)
                                                                                .invoiceItems(List.of(item))
                                                                       );
        FieldUtils.writeField(generatedInvoice, "id", invoiceId, true);

        when(this.invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(generatedInvoice));
        when(this.getBusinessPartnersLocalPort.getById(businessPartnerId)).thenReturn(Optional.of(createBusinessPartnerCompany(businessPartnerId, "Gold AG")));
        when(this.getBusinessPartnersLocalPort.getById(intermediaryBusinessPartnerId)).thenReturn(Optional.of(createBusinessPartnerCompany(intermediaryBusinessPartnerId, "Altersheim Zürich")));
    }

    private BusinessPartner createBusinessPartnerCompany(final String id, final String name) {
        return new BusinessPartner(id, name, "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.NE);
    }
}
