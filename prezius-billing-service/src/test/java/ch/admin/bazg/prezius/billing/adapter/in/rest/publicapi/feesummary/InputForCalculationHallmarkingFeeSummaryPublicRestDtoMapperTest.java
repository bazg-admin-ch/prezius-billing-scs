package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.publicapi.model.ComplaintInput;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingFeeSummaryRequestDto;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingInput;
import ch.admin.bazg.prezius.billing.publicapi.model.OrderInput;
import ch.admin.bazg.prezius.billing.publicapi.model.PositionInput;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {InputForCalculationHallmarkingFeeSummaryPublicRestDtoMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class InputForCalculationHallmarkingFeeSummaryPublicRestDtoMapperTest {

    private final InputForCalculationHallmarkingFeeSummaryPublicRestDtoMapper mapperUnderTest;

    @Test
    void toInput_whenReceiveInputForCalculationFeeSummary_thenMapToInput() {
        final PositionInput positionInput = generatePositionInput();
        final ComplaintInput complaintInput = generateComplaintInput();
        final HallmarkingInput hallmarkingInput = HallmarkingInput.builder()
                .hallmarkingMethod(HallmarkingInput.HallmarkingMethodEnum.LASER)
                .hallmarkingType(HallmarkingInput.HallmarkingTypeEnum.SINGLE_SWISS)
                .build();

        final HallmarkingFeeSummaryRequestDto inputForCalculationFeeSummaryPublicRestDto = this.generateInputForCalculationDto(List.of(positionInput), List.of(complaintInput),
                Map.of(positionInput.getId().toString(), List.of(hallmarkingInput)));

        final GetHallmarkingFeeSummaryQuery.Input input = this.mapperUnderTest.toInput(inputForCalculationFeeSummaryPublicRestDto);

        assertThat(inputForCalculationFeeSummaryPublicRestDto.getOrderInput().getPositionsInput())
                .usingRecursiveComparison()
                .isEqualTo(input.orderInput().positions());

        final var mappedComparisonInput = inputForCalculationFeeSummaryPublicRestDto.getHallmarkingsPerPositionInput()
                .entrySet()
                .stream()
                .map(stringListEntry -> new AbstractMap.SimpleEntry<>(UUID.fromString(stringListEntry.getKey()), stringListEntry.getValue()) {
                })
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        assertThat(mappedComparisonInput)
                .usingRecursiveComparison()
                .isEqualTo(input.hallmarkingsPerPositionInput());

        assertThat(inputForCalculationFeeSummaryPublicRestDto.getOrderInput())
                .usingRecursiveComparison()
                .ignoringFields("positionsInput", "positions")
                .isEqualTo(input.orderInput());
        assertThat(inputForCalculationFeeSummaryPublicRestDto.getComplaintInput())
                .usingRecursiveComparison()
                .isEqualTo(input.complaintInput());
    }

    @Test
    void toInput_whenListsAndMapAreNull_thenMapToEmptyListAndMap() {
        final HallmarkingFeeSummaryRequestDto inputForCalculationFeeSummaryPublicRestDto = generateInputForCalculationDto(null, null, null);

        final GetHallmarkingFeeSummaryQuery.Input input = this.mapperUnderTest.toInput(inputForCalculationFeeSummaryPublicRestDto);

        assertThat(input.orderInput().positions()).isEmpty();
        assertThat(input.complaintInput()).isEmpty();
        assertThat(input.hallmarkingsPerPositionInput()).isEmpty();
    }

    private HallmarkingFeeSummaryRequestDto generateInputForCalculationDto(final List<PositionInput> positionInputs,
                                                                           final List<ComplaintInput> complaintInputs,
                                                                           final Map<String, List<HallmarkingInput>> hallmarkingsPerPositionInputs) {

        final OrderInput orderInput = generateOrderInput(positionInputs);

        return HallmarkingFeeSummaryRequestDto.builder()
                .orderInput(orderInput)
                .complaintInput(complaintInputs)
                .hallmarkingsPerPositionInput(hallmarkingsPerPositionInputs)
                .build();
    }

    private ComplaintInput generateComplaintInput() {
        return ComplaintInput.builder()
                .complaintId(UUID.randomUUID())
                .contestedBatchCount(0)
                .contestedPieceCount(0)
                .immediateCompliance(false)
                .positionId(UUID.randomUUID())
                .build();
    }

    private OrderInput generateOrderInput(final List<PositionInput> positionInputs) {
        return OrderInput.builder()
                .orderBusinessId("orderBusinessId")
                .positionsInput(positionInputs)
                .certifiedMaterial(false)
                .hallmarkingLocation(OrderInput.HallmarkingLocationEnum.OFFICE)
                .build();
    }

    private PositionInput generatePositionInput() {
        return PositionInput.builder()
                .id(UUID.randomUUID())
                .ag(true)
                .au(false)
                .pd(false)
                .pt(false)
                .batchCount(1)
                .pieceCount(30)
                .deliveryCost(BigDecimal.valueOf(10.0))
                .goodsType(PositionInput.GoodsTypeEnum.WATCH_CASE)
                .number(1)
                .build();
    }
}
