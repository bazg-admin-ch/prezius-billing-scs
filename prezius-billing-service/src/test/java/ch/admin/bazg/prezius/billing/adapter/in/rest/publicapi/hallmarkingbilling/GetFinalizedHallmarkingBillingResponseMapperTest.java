package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedHallmarkingBillingQuery;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {GetFinalizedHallmarkingBillingResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetFinalizedHallmarkingBillingResponseMapperTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();

    private final GetFinalizedHallmarkingBillingResponseMapper mapperUnderTest;

    @Test
    void toResponseDto_whenCalled_thenReturnMapped() {
        final var billing = BillingGenerator.generateForHallmarking(b -> b.invoiceItem(InvoiceItemGenerator.generateForHallmarking()));
        final var fee = feeGenerator.generateForHallmarking();
        final var mappingInput = new GetFinalizedHallmarkingBillingQuery.Output(billing, fee);

        final var mapped = mapperUnderTest.toResponseDto(mappingInput);

        assertThat(mapped.orderId()).isEqualTo(billing.getInvoiceItem().getBillableId());
        assertThat(mapped.orderBusinessId()).isEqualTo(billing.getInvoiceItem().getBillableBusinessId());
        assertThat(mapped.businessPartnerId()).isEqualTo(billing.getInvoiceItem().getBusinessPartnerId());
        assertThat(mapped.intermediaryBusinessPartnerId()).isEqualTo(billing.getInvoiceItem().getIntermediaryBusinessPartnerId());
        assertThat(mapped.office()).isEqualTo(billing.getInvoiceItem().getOffice());
        assertThat(mapped.acceptanceFee()).isEqualTo(billing.getAcceptanceCosts());
        assertThat(mapped.shippingFee()).isEqualTo(billing.getShippingCosts());
        assertThat(mapped.onSiteControlHallmarkingFee().totalPrice()).isEqualTo(billing.getOnSiteControlHallmarkingCosts());
        assertThat(mapped.onSiteControlHallmarkingFee().hours()).isEqualTo(fee.getOnSiteControlHallmarkingFeeHours());
        assertThat(mapped.onSiteTransferFee().totalPrice()).isEqualTo(billing.getOnSiteTransferCosts());
        assertThat(mapped.onSiteTransferFee().hours()).isEqualTo(fee.getOnSiteTransferFeeHours());
        assertThat(mapped.transferFee()).isEqualTo(billing.getTransferCosts());
        assertThat(mapped.packingFee().totalPrice()).isEqualTo(billing.getPackingCosts());
        assertThat(mapped.packingFee().hours()).isEqualTo(fee.getPackingFeeHours());
        assertThat(mapped.complaintControlFee().totalPrice()).isEqualTo(billing.getComplaintControlCosts());
        assertThat(mapped.complaintControlFee().hours()).isEqualTo(fee.getComplaintFeeHours());
        assertThat(mapped.additionalContractFee()).isEqualTo(billing.getAdditionalContractCosts());
        assertThat(mapped.totalCostNoVat()).isEqualTo(billing.getTotalCostNoVat());
        assertThat(mapped.totalCostWithVat()).isEqualTo(billing.getTotalCostWithVat());
        assertThat(mapped.vat().vatAmount()).isEqualTo(billing.getVat().getVatAmount());
        assertThat(mapped.vat().vatSubjectAmount()).isEqualTo(billing.getVat().getVatSubjectAmount());
        assertThat(mapped.vat().vatPercent()).isEqualTo(billing.getVat().getVatPercent());

        assertThat(mapped.billingPositions()).hasSize(billing.getHallmarkingPositions().size());
        assertPositions(mapped.billingPositions().getFirst(), billing.getHallmarkingPositions().getFirst());
    }

    @Test
    void toPositionDto_whenCalled_thenReturnMapped() {
        final var billing = BillingGenerator.generateForHallmarking(b -> b.invoiceItem(InvoiceItemGenerator.generateForHallmarking()));
        final var billingPosition = billing.getHallmarkingPositions().getFirst();

        final var mapped = mapperUnderTest.toPositionDto(billingPosition);

        assertPositions(mapped, billingPosition);
    }

    private void assertPositions(final GetFinalizedHallmarkingBillingResponseDto.BillingPositionDto mapped, final HallmarkingBillingPosition billingPosition) {
        assertThat(mapped.id()).isEqualTo(billingPosition.getId());
        assertThat(mapped.positionNumber()).isEqualTo(billingPosition.getPositionNumber());
        assertThat(mapped.goodsType()).isEqualTo(billingPosition.getGoodsType());
        assertThat(mapped.silver()).isEqualTo(billingPosition.isSilver());
        assertThat(mapped.gold()).isEqualTo(billingPosition.isGold());
        assertThat(mapped.platinum()).isEqualTo(billingPosition.isPlatinum());
        assertThat(mapped.palladium()).isEqualTo(billingPosition.isPalladium());
        assertThat(mapped.notContestedBatchCount()).isEqualTo(billingPosition.getNotContestedBatchCount());
        assertThat(mapped.notContestedPieceCount()).isEqualTo(billingPosition.getNotContestedPieceCount());
        assertThat(mapped.clientReference()).isEqualTo(billingPosition.getClientReference());
        assertThat(mapped.hallmarkingMethod()).isEqualTo(billingPosition.getHallmarkingMethod());
        assertThat(mapped.hallmarkingType()).isEqualTo(billingPosition.getHallmarkingType());
        assertThat(mapped.price()).isEqualTo(billingPosition.getPrice());
        assertThat(mapped.pricePerPiece()).isEqualTo(billingPosition.getPricePerPiece());
    }
}
