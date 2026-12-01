package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.validation;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder(toBuilder = true)
record ComplaintDto(
        UUID complaintId,
        UUID positionId,
        Boolean immediateCompliance,
        Integer contestedBatchCount,
        Integer contestedPieceCount,
        BigDecimal complaintControlFeeHours) {
}
