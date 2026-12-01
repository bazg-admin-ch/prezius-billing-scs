package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Validated
public interface GetHallmarkingFeeSummaryQuery {

    Output get(@Valid @NotNull final Input input);

    @Builder
    record Input(
            @Valid @NotNull HallmarkingOrder orderInput,
            @NotNull List<@Valid ComplaintInput> complaintInput,
            @NotNull Map<UUID, List<@Valid Hallmarking>> hallmarkingsPerPositionInput

    ) {
        @Builder
        public record ComplaintInput(
                @NotNull UUID complaintId,
                @NotNull UUID positionId,
                boolean immediateCompliance,
                int contestedBatchCount,
                int contestedPieceCount
        ) {
        }
    }

    @Builder
    record Output(BigDecimal totalCostWithVat,
                  boolean furtherFees,
                  List<PositionCostOutput> positionCosts) {

        @Builder
        public record PositionCostOutput(
                UUID positionId,
                int number,
                int pieceCount,
                BigDecimal pricePerPiece,
                BigDecimal totalPrice
        ) {
        }
    }
}
