package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.hallmarking;

import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder(toBuilder = true)
record GetHallmarkingOutputRestDto(
        UUID id,
        UUID positionId,
        String orderBusinessId,
        HallmarkingType hallmarkingType,
        HallmarkingMethod hallmarkingMethod,
        String hallmarkingToolReference,
        LocalDateTime creationDate) {
}