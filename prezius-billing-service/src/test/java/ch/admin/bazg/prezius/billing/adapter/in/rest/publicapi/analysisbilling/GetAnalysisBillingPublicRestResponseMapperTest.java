package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysisbilling;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedAnalysisBillingQuery;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {GetAnalysisBillingPublicRestResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetAnalysisBillingPublicRestResponseMapperTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();

    private final GetAnalysisBillingPublicRestResponseMapper mapperUnderTest;

    @Test
    void toResponseDto_whenCalled_thenReturnMapped() {
        final var billing = BillingGenerator.generateForAnalysis(b -> b.invoiceItem(InvoiceItemGenerator.generateForHallmarking()));
        final var fee = feeGenerator.generateForAnalysis();
        final var mappingInput = new GetFinalizedAnalysisBillingQuery.Output(billing, fee);

        final var mapped = mapperUnderTest.toResponseDto(mappingInput);

        assertThat(mapped.orderBusinessId()).isEqualTo(billing.getInvoiceItem().getBillableBusinessId());
        assertThat(mapped.businessPartnerId()).isEqualTo(billing.getInvoiceItem().getBusinessPartnerId());
        assertThat(mapped.intermediaryBusinessPartnerId()).isEqualTo(billing.getInvoiceItem().getIntermediaryBusinessPartnerId());
        assertThat(mapped.office()).isEqualTo(billing.getInvoiceItem().getOffice());
        assertThat(mapped.shippingFee()).isEqualTo(billing.getShippingCosts());
        assertThat(mapped.packingFee().totalPrice()).isEqualTo(billing.getPackingCosts());
        assertThat(mapped.packingFee().hours()).isEqualTo(fee.getPackingFeeHours());
        assertThat(mapped.totalCostNoVat()).isEqualTo(billing.getTotalCostNoVat());
        assertThat(mapped.totalCostWithVat()).isEqualTo(billing.getTotalCostWithVat());
        assertThat(mapped.vat().vatAmount()).isEqualTo(billing.getVat().getVatAmount());
        assertThat(mapped.vat().vatSubjectAmount()).isEqualTo(billing.getVat().getVatSubjectAmount());
        assertThat(mapped.vat().vatPercent()).isEqualTo(billing.getVat().getVatPercent());
        assertThat(mapped.analysisType()).isEqualTo(billing.getAnalysisType());
        assertThat(mapped.analysisOption()).isEqualTo(billing.getAnalysisOption());
        assertThat(mapped.clientReference()).isEqualTo(billing.getClientReference());


        assertThat(mapped.billingPositions()).hasSize(billing.getAnalysisPositions().size());
        assertThat(mapped.billingPositions().getFirst().id()).isEqualTo(billing.getBillingPositions().getFirst().getId());
    }

    @Test
    void toPositionDto_whenCalled_thenReturnMapped() {
        final var billing = BillingGenerator.generateForAnalysis(b -> b.invoiceItem(InvoiceItemGenerator.generateForHallmarking()));
        final var billingPosition = billing.getAnalysisPositions().getFirst();

        final var mapped = mapperUnderTest.toPositionDto(billingPosition);

        assertThat(mapped.id()).isEqualTo(billingPosition.getId());
        assertThat(mapped.positionNumber()).isEqualTo(billingPosition.getPositionNumber());
        assertThat(mapped.price()).isEqualTo(billingPosition.getPrice());
        assertThat(mapped.description()).isEqualTo(billingPosition.getDescription());
    }

}
