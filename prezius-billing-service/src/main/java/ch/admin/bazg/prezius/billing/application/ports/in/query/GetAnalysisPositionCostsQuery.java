package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.UUID;

@Validated
public interface GetAnalysisPositionCostsQuery {

    Output getByPositionId(@NotNull @Valid Input input);

    record Input(
            @NotNull UUID positionId,
            @NotNull @PositiveOrZero BigDecimal feeHours,
            @NotNull AnalysisType analysisType,
            boolean arbitraryAnalysisNeeded,
            AnalysisOption analysisOption,
            boolean ag,
            boolean au,
            boolean pt,
            boolean pd
    ) {}

    record Output(BigDecimal costs, boolean isOverriddenByEmployee) {}
}
