package ch.admin.bazg.prezius.billing.application.implementation.getfeesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling.HallmarkingBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalHallmarkingBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPositionInfo;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery.Input.ComplaintInput;
import static ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery.Output.PositionCostOutput;
import static java.util.Comparator.comparingInt;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class GetHallmarkingFeeSummaryHandler implements GetHallmarkingFeeSummaryQuery {

    private final GetHallmarkingFeePort getHallmarkingFeePort;

    @Override
    public Output get(final Input input) {

        final List<ComplaintInput> complaintsInput = input.complaintInput();
        final HallmarkingOrder hallmarkingOrder = input.orderInput();
        final List<HallmarkingPositionInfo> hallmarkingPositionInfos = hallmarkingOrder.positions().stream()
                                                                                       .map(p -> mapToSingleInfoItem(p, input.hallmarkingsPerPositionInput(), complaintsInput))
                                                                                       .toList();

        final HallmarkingFee hallmarkingFee = this.getHallmarkingFeePort.getByOrderBusinessId(hallmarkingOrder.orderBusinessId())
                                                                        .orElse(HallmarkingFee.createNew(hallmarkingOrder.orderBusinessId(), hallmarkingOrder.orderId(), null));

        final Map<UUID, HallmarkingBillingPosition> positionCosts = HallmarkingBillingCalculationService.calculatePositionsCosts(hallmarkingOrder, hallmarkingPositionInfos);

        final AdditionalHallmarkingBillingCosts additionalCost = HallmarkingBillingCalculationService.calculateAdditionalCost(hallmarkingOrder, hallmarkingFee);

        final BigDecimal totalPriceWithFees = sumTotalPriceWithFees(positionCosts.values().stream().toList(), additionalCost.totalWithVat());

        final boolean additionalCostExists = additionalCost.totalWithVat().compareTo(BigDecimal.ZERO) != 0;
        final List<PositionCostOutput> output = positionCosts.keySet().stream()
                                                             .map(key -> {
                                                                 final var pc = positionCosts.get(key);
                                                                 return new PositionCostOutput(key, pc.getPositionNumber(), pc.getNotContestedPieceCount(),
                                                                                               pc.getPricePerPiece(), pc.getPrice());
                                                             })
                                                             .sorted(comparingInt(GetHallmarkingFeeSummaryQuery.Output.PositionCostOutput::number))
                                                             .toList();
        return new Output(totalPriceWithFees, additionalCostExists, output);
    }


    BigDecimal sumTotalPriceWithFees(final List<HallmarkingBillingPosition> positionCosts, final BigDecimal furtherFees) {
        return positionCosts.stream()
                            .map(HallmarkingBillingPosition::getPrice)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .add(furtherFees);
    }


    HallmarkingPositionInfo mapToSingleInfoItem(
            final HallmarkingPosition position,
            final Map<UUID, List<Hallmarking>> hallmarkingsByPositionMap,
            final List<ComplaintInput> complaintInput) {
        final List<Hallmarking> hallmarkings = hallmarkingsByPositionMap.getOrDefault(position.id(), List.of());
        final var notContestedCount = this.calculateNotContestedCount(position, complaintInput);
        return new HallmarkingPositionInfo(
                position,
                notContestedCount.notContestedPieceCount(),
                notContestedCount.notContestedBatchCount(),
                hallmarkings
        );
    }

    NotContestedCount calculateNotContestedCount(final HallmarkingPosition position, final List<ComplaintInput> complaintInputs) {
        final Optional<ComplaintInput> complaintOptional = complaintInputs.stream().filter(c -> c.positionId().equals(position.id())).findFirst();
        return complaintOptional.map(complaint -> {
            if (complaint.immediateCompliance()) {
                return new NotContestedCount(position.batchCount(), position.pieceCount());
            }
            return new NotContestedCount(
                    position.batchCount() - complaint.contestedBatchCount(),
                    position.pieceCount() - complaint.contestedPieceCount());
        }).orElse(new NotContestedCount(position.batchCount(), position.pieceCount()));
    }

    record NotContestedCount(int notContestedBatchCount, int notContestedPieceCount) {}

}
