package ch.admin.bazg.prezius.billing.application.implementation.getfeesummary;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingLocation;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery.Input;
import static ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery.Input.ComplaintInput;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetHallmarkingFeeSummaryHandlerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "1000131417";

    private final GetHallmarkingFeeSummaryHandler getHallmarkingFeeSummaryHandler;

    @MockitoBean
    private GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    @MockitoBean
    private StoreBusinessPartnersPort storeBusinessPartnersPort;

    @BeforeEach
    void generateBusinessPartner() {
        when(getBusinessPartnersLocalPort.getById(BUSINESS_PARTNER_ID)).thenReturn(Optional.of(businessPartnerGenerator.generate()));
    }

    @Test
    void get_whenPositionsWithDeliveryCostAndMoreThenTenPiecesAndLocationOffice_thenWithFurtherFeesAndTotalPriceWithFees() {
        final UUID positionId1 = UUID.randomUUID();
        final UUID positionId2 = UUID.randomUUID();
        final var positionInput1 = generatePositionInput(positionId1, true, false, 100, new BigDecimal("10.00"), GoodsType.JEWELRY, 1);
        final var positionInput2 = generatePositionInput(positionId2, false, true, 50, new BigDecimal("20.00"), GoodsType.NO_CONTROL, 2);
        final var orderInput = generateOrderInput("orderBusinessId", List.of(positionInput1, positionInput2), HallmarkingLocation.OFFICE);
        final var complaintInput = generateComplaintInput(positionId1);
        final var hallmarkingInput1 = generateHallmarkingInput(HallmarkingType.SINGLE_SWISS, HallmarkingMethod.LASER);
        final var hallmarkingInput2 = generateHallmarkingInput(HallmarkingType.DOUBLE, HallmarkingMethod.MECHANICAL);
        final var input = generateInputForFeeSummary(orderInput, List.of(complaintInput), Map.of(positionId2, List.of(hallmarkingInput2), positionId1, List.of(hallmarkingInput1)));

        final var output = this.getHallmarkingFeeSummaryHandler.get(input);
        assertThat(output.furtherFees()).isTrue();
        assertThat(output.totalCostWithVat()).isEqualTo(new BigDecimal("543.00"));
        assertThat(output.positionCosts()).hasSize(2);

        final var positionCostOutput1 = output.positionCosts().getFirst();
        assertThat(positionCostOutput1.positionId()).isEqualTo(positionId1);
        assertThat(positionCostOutput1.number()).isEqualTo(1);
        assertThat(positionCostOutput1.pieceCount()).isEqualTo(positionInput1.pieceCount() - complaintInput.contestedPieceCount());
        assertThat(positionCostOutput1.totalPrice()).isEqualTo(new BigDecimal("448.00"));
        assertThat(positionCostOutput1.pricePerPiece()).isEqualTo(new BigDecimal("5.60"));

        final var positionCostOutput2 = output.positionCosts().get(1);
        assertThat(positionCostOutput2.positionId()).isEqualTo(positionId2);
        assertThat(positionCostOutput2.number()).isEqualTo(2);
        assertThat(positionCostOutput2.pieceCount()).isEqualTo(positionInput2.pieceCount());
        assertThat(positionCostOutput2.totalPrice()).isEqualTo(new BigDecimal("65.00"));
        assertThat(positionCostOutput2.pricePerPiece()).isEqualTo(new BigDecimal("1.30"));

        final var furtherFees = output.totalCostWithVat().subtract(positionCostOutput1.totalPrice().add(positionCostOutput2.totalPrice()));
        assertThat(furtherFees).isEqualTo(positionInput1.deliveryCost().add(positionInput2.deliveryCost()));
    }

    @Test
    void get_whenPositionsWithoutDeliveryCostAndPieceCountMoreThenTenAndLocationClient_thenWithoutFurtherFees() {
        final UUID positionId1 = UUID.randomUUID();
        final UUID positionId2 = UUID.randomUUID();
        final var positionInput1 = generatePositionInput(positionId1, true, false, 100, new BigDecimal("0.00"), GoodsType.JEWELRY, 1);
        final var positionInput2 = generatePositionInput(positionId2, false, true, 50, new BigDecimal("0.00"), GoodsType.NO_CONTROL, 2);
        final var orderInput = generateOrderInput("orderBusinessId", List.of(positionInput1, positionInput2), HallmarkingLocation.OFFICE);
        final var complaintInput = generateComplaintInput(positionId1);
        final var hallmarkingInput1 = generateHallmarkingInput(HallmarkingType.SINGLE_SWISS, HallmarkingMethod.LASER);
        final var hallmarkingInput2 = generateHallmarkingInput(HallmarkingType.DOUBLE, HallmarkingMethod.MECHANICAL);
        final var input = generateInputForFeeSummary(orderInput, List.of(complaintInput), Map.of(positionId2, List.of(hallmarkingInput2), positionId1, List.of(hallmarkingInput1)));

        final var output = this.getHallmarkingFeeSummaryHandler.get(input);
        assertThat(output.furtherFees()).isFalse();
        assertThat(output.totalCostWithVat()).isEqualTo(new BigDecimal("513.00"));
        assertThat(output.positionCosts()).hasSize(2);

        final var positionCostOutput1 = output.positionCosts().getFirst();
        assertThat(positionCostOutput1.positionId()).isEqualTo(positionId1);
        assertThat(positionCostOutput1.number()).isEqualTo(1);
        assertThat(positionCostOutput1.pieceCount()).isEqualTo(positionInput1.pieceCount() - complaintInput.contestedPieceCount());
        assertThat(positionCostOutput1.totalPrice()).isEqualTo(new BigDecimal("448.00"));
        assertThat(positionCostOutput1.pricePerPiece()).isEqualTo(new BigDecimal("5.60"));

        final var positionCostOutput2 = output.positionCosts().get(1);
        assertThat(positionCostOutput2.positionId()).isEqualTo(positionId2);
        assertThat(positionCostOutput2.number()).isEqualTo(2);
        assertThat(positionCostOutput2.pieceCount()).isEqualTo(positionInput2.pieceCount());
        assertThat(positionCostOutput2.totalPrice()).isEqualTo(new BigDecimal("65.00"));
        assertThat(positionCostOutput2.pricePerPiece()).isEqualTo(new BigDecimal("1.30"));
    }

    @Test
    void get_whenLocationClientAndEmptyListsAndMapWithoutPositionsAndComplaintsAndHallmarkings_thenWithoutFurtherFeesAndTotalPriceZero() {
        final var orderInput = generateOrderInput("orderBusinessId", List.of(), HallmarkingLocation.CLIENT);
        final var input = generateInputForFeeSummary(orderInput, List.of(), Map.of());

        final var output = this.getHallmarkingFeeSummaryHandler.get(input);
        assertThat(output.furtherFees()).isFalse();
        assertThat(output.totalCostWithVat()).isEqualTo(new BigDecimal("0.00"));
        assertThat(output.positionCosts()).isEmpty();
    }

    @Test
    void get_whenLocationOfficeAndEmptyListsAndMapWithoutPositionsAndComplaintsAndHallmarkings_thenWithAcceptanceFurtherFeesAndTotalPrice() {
        final var orderInput = generateOrderInput("orderBusinessId", List.of(), HallmarkingLocation.OFFICE);
        final var input = generateInputForFeeSummary(orderInput, List.of(), Map.of());

        final var output = this.getHallmarkingFeeSummaryHandler.get(input);
        assertThat(output.furtherFees()).isTrue();
        assertThat(output.totalCostWithVat()).isEqualTo(new BigDecimal("20.00"));
        assertThat(output.positionCosts()).isEmpty();
    }

    private static Input generateInputForFeeSummary(final HallmarkingOrder orderInput,
                                                    final List<ComplaintInput> complaintInputs,
                                                    final Map<UUID, List<Hallmarking>> hallmarkingsPerPositionInputs) {
        return Input.builder()
                .orderInput(orderInput)
                .complaintInput(complaintInputs)
                .hallmarkingsPerPositionInput(hallmarkingsPerPositionInputs)
                .build();
    }

    private static ComplaintInput generateComplaintInput(final UUID positionId) {
        return ComplaintInput.builder()
                .complaintId(UUID.randomUUID())
                .contestedBatchCount(0)
                .contestedPieceCount(20)
                .immediateCompliance(false)
                .positionId(positionId)
                .build();
    }

    private static HallmarkingOrder generateOrderInput(final String orderBusinessId, final List<HallmarkingPosition> positionInputs,
                                                       final HallmarkingLocation hallmarkingLocation) {
        return HallmarkingOrder.builder()
                .orderBusinessId(orderBusinessId)
                .orderId(UUID.randomUUID())
                .businessPartnerId(BUSINESS_PARTNER_ID)
                .positions(positionInputs)
                .certifiedMaterial(true)
                .hallmarkingLocation(hallmarkingLocation)
                .build();
    }

    private static HallmarkingPosition generatePositionInput(final UUID positionId, final boolean isAg,
                                                             final boolean isPd, final int pieceCount,
                                                             final BigDecimal deliveryCost, final GoodsType goodsType, final int number) {
        return HallmarkingPosition.builder()
                .id(positionId)
                .ag(isAg)
                .au(false)
                .pd(isPd)
                .pt(true)
                .batchCount(1)
                .pieceCount(pieceCount)
                .deliveryCost(deliveryCost)
                .goodsType(goodsType)
                .number(number)
                .build();
    }

    private static Hallmarking generateHallmarkingInput(final HallmarkingType hallmarkingType, final HallmarkingMethod hallmarkingMethod) {
        return Hallmarking.builder()
                .hallmarkingType(hallmarkingType)
                .hallmarkingMethod(hallmarkingMethod)
                .build();
    }
}
