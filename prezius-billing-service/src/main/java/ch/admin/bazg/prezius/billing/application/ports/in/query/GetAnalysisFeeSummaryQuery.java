package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.lang.Nullable;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Validated
public interface GetAnalysisFeeSummaryQuery {

    GetAnalysisFeeSummaryQuery.Output get(@Valid @NotNull final Input input);

    @Builder
    record Input(
            @Valid @NotNull AnalysisOrder orderInput,
            @NotNull Map<@NotNull UUID, @NotNull BigDecimal> analysisFeeHoursByPositionMap
    ) {
    }

    @Builder
    record Output(
            BigDecimal totalCostWithVat,
            Boolean furtherFees,
            List<AnalysisPositionCost> positionCosts
    ) {
        public record AnalysisPositionCost(
                @Nullable UUID positionId,
                @Nullable Integer number,
                @Nullable BigDecimal totalCosts
        ) {
        }
    }

}
