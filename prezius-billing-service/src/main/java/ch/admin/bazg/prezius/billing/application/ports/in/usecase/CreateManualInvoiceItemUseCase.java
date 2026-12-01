package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.application.inputvalidators.ValidCountryCode;
import ch.admin.bazg.prezius.billing.application.inputvalidators.ValidManualInvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Validated
public interface CreateManualInvoiceItemUseCase {
    void process(@Valid @NotNull Input input);

    @ValidManualInvoiceRecipient
    record Input(
            String businessPartnerId,
            @NotEmpty String billableBusinessId,
            @NotEmpty List<@Valid @NotNull Position> positions,
            @NotNull ControlOffice controlOffice,
            @Valid ExternalRecipient externalRecipient,
            boolean isBazgEmployee
    ) {
        public Input(
                String businessPartnerId,
                String billableBusinessId,
                List<Position> positions,
                ControlOffice controlOffice,
                boolean isBazgEmployee) {
            this(businessPartnerId, billableBusinessId, positions, controlOffice, null, isBazgEmployee);
        }

        @AssertTrue(message = "control office CDFC is not allowed for BAZG employees")
        public boolean isBazgEmployeeControlOfficeValid() {
            return !(isBazgEmployee && controlOffice == ControlOffice.CDFC);
        }

        @AssertTrue(message = "only control office CDFC is allowed for NE employees")
        public boolean isNeEmployeeControlOfficeValid() {
            return controlOffice == null || isBazgEmployee || controlOffice == ControlOffice.CDFC;
        }

        @AssertTrue(message = "for NE employees only fee rubric HALLMARKING is allowed")
        public boolean isNeEmployeeFeeRubricsValid() {
            return isBazgEmployee || positions == null || positions.stream()
                    .filter(Objects::nonNull)
                    .map(Position::feeRubric)
                    .filter(Objects::nonNull)
                    .allMatch(feeRubric -> feeRubric == FeeRubric.HALLMARKING);
        }

        @AssertTrue(message = "external recipient is not supported for BAZG control offices")
        public boolean isExternalRecipientSupportedForControlOffice() {
            return externalRecipient == null || controlOffice == null || controlOffice.getTenant() != Tenant.BAZG;
        }

        public record Position(
                @NotNull FeeRubric feeRubric,
                @NotNull @DecimalMin("0") BigDecimal costNoVat
        ) {}

        public record ExternalRecipient(
                @NotBlank @Size(max = 40) String name,
                @NotBlank @Size(max = 40) String addressStreet,
                @NotBlank @Size(max = 10) String addressStreetNumber,
                @NotBlank @Size(max = 40) String city,
                @NotBlank @Size(max = 10) String zipCode,
                @NotBlank @ValidCountryCode String countryCode,
                @NotBlank @Pattern(regexp = "en|de|fr|it") String correspondenceLanguage
        ) {}
    }
}

