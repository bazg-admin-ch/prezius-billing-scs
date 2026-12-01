package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetComplaintsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingsPort;
import ch.admin.bazg.prezius.billing.common.generators.ComplaintGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingPositionGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Complaint;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerateHallmarkingPositionInfoServiceTest {

    @Mock
    private GetHallmarkingsPort getHallmarkingsPort;
    @Mock
    private GetComplaintsPort getComplaintsPort;

    @InjectMocks
    private GenerateHallmarkingPositionInfoService serviceUnderTest;

    private final HallmarkingGenerator hallmarkingGenerator = new HallmarkingGenerator();
    private final ComplaintGenerator complaintGenerator = new ComplaintGenerator();
    private final HallmarkingPositionGenerator positionGenerator  = new HallmarkingPositionGenerator();
    private final HallmarkingOrderGenerator orderGenerator = new HallmarkingOrderGenerator();

    @Test
    void whenHallmarkingsAndComplaintsExist_thenReturnHallmarkingPositionInfoList() {
        final var positionId1 = UUID.randomUUID();
        final var position1 = positionGenerator.generate(p -> p
                        .id(positionId1)
                        .batchCount(3)
                        .pieceCount(30));
        final Hallmarking hallmarkingPosition1No1 = hallmarkingGenerator.generate(h -> h.positionId(positionId1));
        final Hallmarking hallmarkingPosition1No2 = hallmarkingGenerator.generate(h -> h.positionId(positionId1));
        final Complaint complaintPosition1 = complaintGenerator.generate(c -> c
                        .positionId(positionId1)
                        .contestedPieceCount(3)
                        .contestedBatchCount(1)
                        .immediateCompliance(false));

        final var positionId2 = UUID.randomUUID();
        final var position2 = positionGenerator.generate(p -> p
                .id(positionId2)
                .batchCount(5)
                .pieceCount(20));
        final Hallmarking hallmarkingPosition2 = hallmarkingGenerator.generate(h -> h.positionId(positionId2));
        final var order = orderGenerator.generate(o -> o.positions(List.of(position1, position2)));

        when(getHallmarkingsPort.getHallmarkingsPerPosition(order.orderBusinessId())).thenReturn(Map.of(
                positionId1, List.of(hallmarkingPosition1No1, hallmarkingPosition1No2),
                positionId2, List.of(hallmarkingPosition2)));
        when(getComplaintsPort.getAllByOrderId(order.orderId())).thenReturn(Map.of(positionId1, complaintPosition1));

        final var result = serviceUnderTest.generate(order);
        assertThat(result).hasSize(2);
        assertThat(result.getFirst().position()).isEqualTo(position1);
        assertThat(result.getFirst().hallmarkings()).isEqualTo(List.of(hallmarkingPosition1No1, hallmarkingPosition1No2));
        assertThat(result.getFirst().notContestedBatchCount()).isEqualTo(2);
        assertThat(result.getFirst().notContestedPieceCount()).isEqualTo(27);
        assertThat(result.get(1).position()).isEqualTo(position2);
        assertThat(result.get(1).hallmarkings()).isEqualTo(List.of(hallmarkingPosition2));
        assertThat(result.get(1).notContestedBatchCount()).isEqualTo(5);
        assertThat(result.get(1).notContestedPieceCount()).isEqualTo(20);
    }

    @Test
    void whenComplaintImmediateComplianceIsTrue_thenContestedCountsAreIgnored() {
        final var positionId1 = UUID.randomUUID();
        final var position1 = positionGenerator.generate(p -> p
                .id(positionId1)
                .batchCount(3)
                .pieceCount(30));
        final Hallmarking hallmarkingPosition1 = hallmarkingGenerator.generate(h -> h.positionId(positionId1));
        final Complaint complaintPosition1 = complaintGenerator.generate(c -> c
                .positionId(positionId1)
                .contestedPieceCount(3)
                .contestedBatchCount(1)
                .immediateCompliance(true));


        final var order = orderGenerator.generate(o -> o.positions(List.of(position1)));

        when(getHallmarkingsPort.getHallmarkingsPerPosition(order.orderBusinessId())).thenReturn(Map.of(
                positionId1, List.of(hallmarkingPosition1)));
        when(getComplaintsPort.getAllByOrderId(order.orderId())).thenReturn(Map.of(positionId1, complaintPosition1));

        final var result = serviceUnderTest.generate(order);
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().position()).isEqualTo(position1);
        assertThat(result.getFirst().hallmarkings()).isEqualTo(List.of(hallmarkingPosition1));
        assertThat(result.getFirst().notContestedBatchCount()).isEqualTo(3);
        assertThat(result.getFirst().notContestedPieceCount()).isEqualTo(30);
    }

    @Test
    void whenComplaintImmediateComplianceIsNull_thenContestedCountsAreIgnored() {
        final var positionId1 = UUID.randomUUID();
        final var position1 = positionGenerator.generate(p -> p
                .id(positionId1)
                .batchCount(3)
                .pieceCount(30));
        final Hallmarking hallmarkingPosition1 = hallmarkingGenerator.generate(h -> h.positionId(positionId1));
        final Complaint complaintPosition1 = complaintGenerator.generate(c -> c
                .positionId(positionId1)
                .contestedPieceCount(3)
                .contestedBatchCount(1)
                .immediateCompliance(null));


        final var order = orderGenerator.generate(o -> o.positions(List.of(position1)));

        when(getHallmarkingsPort.getHallmarkingsPerPosition(order.orderBusinessId())).thenReturn(Map.of(
                positionId1, List.of(hallmarkingPosition1)));
        when(getComplaintsPort.getAllByOrderId(order.orderId())).thenReturn(Map.of(positionId1, complaintPosition1));

        final var result = serviceUnderTest.generate(order);
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().position()).isEqualTo(position1);
        assertThat(result.getFirst().hallmarkings()).isEqualTo(List.of(hallmarkingPosition1));
        assertThat(result.getFirst().notContestedBatchCount()).isEqualTo(3);
        assertThat(result.getFirst().notContestedPieceCount()).isEqualTo(30);
    }

    @Test
    void whenOrderHasNoPositions_thenReturnEmptyList() {
       final var order = orderGenerator.generate(o -> o.positions(List.of()));

        final var result = serviceUnderTest.generate(order);

        assertThat(result).isEmpty();
    }

    @Test
    void whenNoHallmarkingsAndComplaintsAreFound_thenReturnWithEmptyHallmarkingList() {
        final var positionId1 = UUID.randomUUID();
        final var position1 = positionGenerator.generate(p -> p
                .id(positionId1)
                .batchCount(3)
                .pieceCount(30));

        final var order = orderGenerator.generate(o -> o.positions(List.of(position1)));

        when(getHallmarkingsPort.getHallmarkingsPerPosition(order.orderBusinessId())).thenReturn(Map.of());
        when(getComplaintsPort.getAllByOrderId(order.orderId())).thenReturn(Map.of());

        final var result = serviceUnderTest.generate(order);
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().position()).isEqualTo(position1);
        assertThat(result.getFirst().hallmarkings()).isEqualTo(List.of());
        assertThat(result.getFirst().notContestedBatchCount()).isEqualTo(3);
        assertThat(result.getFirst().notContestedPieceCount()).isEqualTo(30);
    }

}