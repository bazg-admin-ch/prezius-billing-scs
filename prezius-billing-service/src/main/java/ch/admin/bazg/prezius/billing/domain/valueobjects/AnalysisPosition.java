package ch.admin.bazg.prezius.billing.domain.valueobjects;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder(toBuilder = true)
public record AnalysisPosition(
        UUID id,
        UUID orderId,
        String orderBusinessId,
        int number,
        String description,
        BigDecimal deliveryCost
) {}
