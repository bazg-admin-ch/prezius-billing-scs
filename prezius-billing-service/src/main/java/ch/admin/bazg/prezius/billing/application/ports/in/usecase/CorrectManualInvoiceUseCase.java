package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Validated
public interface CorrectManualInvoiceUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID invoiceId,
            @NotNull @Min(0) Long invoiceVersion,
            @NotNull List<@Valid @NotNull UpdatedPositionInput> updatedPositions,
            @NotNull List<@Valid @NotNull NewPositionInput> newPositions,
            @NotNull AuthorizationInfo authorizationInfo,
            boolean isBazgEmployee
    ) {
        @AssertTrue(message = "duplicate positionId in updatedPositions is not allowed")
        public boolean isUpdatedPositionIdsUnique() {
            if (updatedPositions == null) {
                return true;
            }
            final List<UUID> ids = updatedPositions.stream()
                    .filter(Objects::nonNull)
                    .map(UpdatedPositionInput::positionId)
                    .filter(Objects::nonNull)
                    .toList();
            return ids.size() == Set.copyOf(ids).size();
        }

        @AssertTrue(message = "at least one updated or new position is required")
        public boolean isPositionsProvided() {
            return (updatedPositions != null && !updatedPositions.isEmpty())
                    || (newPositions != null && !newPositions.isEmpty());
        }

        public record UpdatedPositionInput(
                @NotNull UUID positionId,
                @NotNull @DecimalMin("0") BigDecimal costNoVat
        ) {}

        public record NewPositionInput(
                @NotNull FeeRubric feeRubric,
                @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal costNoVat
        ) {}
    }
}
