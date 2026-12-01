package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetComplaintsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingsPort;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Complaint;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPositionInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GenerateHallmarkingPositionInfoService {

    private final GetHallmarkingsPort getHallmarkingsPort;
    private final GetComplaintsPort getComplaintsPort;

    public List<HallmarkingPositionInfo> generate(final HallmarkingOrder order) {

        final var hallmarkingsByPositionMap = getHallmarkingsPort.getHallmarkingsPerPosition(order.orderBusinessId());
        final var complaintsByPositionMap = getComplaintsPort.getAllByOrderId(order.orderId());
        return order.positions().stream()
                .map(position -> this.mapToSingleInfoItem(position, hallmarkingsByPositionMap, complaintsByPositionMap))
                .toList();
    }

    private HallmarkingPositionInfo mapToSingleInfoItem(
            HallmarkingPosition position,
            Map<UUID, List<Hallmarking>> hallmarkingsByPositionMap,
            Map<UUID, Complaint> complaintsByPositionMap) {
        final List<Hallmarking> hallmarkings = hallmarkingsByPositionMap.getOrDefault(position.id(), List.of());
        final var notContestedCount = this.calculateNotContestedCount(position, complaintsByPositionMap);
        return new HallmarkingPositionInfo(
                position,
                notContestedCount.notContestedPieceCount(),
                notContestedCount.notContestedBatchCount(),
                hallmarkings
        );
    }

    private NotContestedCount calculateNotContestedCount(final HallmarkingPosition position, Map<UUID, Complaint> complaintsByPositionMap) {
        final Complaint complaint = complaintsByPositionMap.get(position.id());
        return complaint != null && Boolean.FALSE.equals(complaint.immediateCompliance())
                ? new NotContestedCount(
                        position.batchCount() - complaint.contestedBatchCount(),
                        position.pieceCount() - complaint.contestedPieceCount())
                : new NotContestedCount(position.batchCount(), position.pieceCount());
    }

    private record NotContestedCount(int notContestedBatchCount, int notContestedPieceCount) {}
}
