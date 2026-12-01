package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import lombok.Builder;

import java.util.UUID;

@Builder(toBuilder = true)
public record Hallmarking(
        UUID id,
        UUID positionId,
        HallmarkingType hallmarkingType,
        HallmarkingMethod hallmarkingMethod,
        String hallmarkingToolReference) {
}
