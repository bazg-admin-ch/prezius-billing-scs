package ch.admin.bazg.prezius.billing.domain.valueobjects;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder(toBuilder = true)
public record Complaint(
        UUID positionId,
        Boolean immediateCompliance,
        int contestedBatchCount,
        int contestedPieceCount,
        BigDecimal complaintControlFeeHours) {
}
