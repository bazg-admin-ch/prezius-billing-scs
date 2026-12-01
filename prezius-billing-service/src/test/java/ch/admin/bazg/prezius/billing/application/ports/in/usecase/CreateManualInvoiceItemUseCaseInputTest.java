package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CreateManualInvoiceItemUseCaseInputTest {

    private static final String BAZG_EMPLOYEE_CONTROL_OFFICE_MESSAGE = "control office CDFC is not allowed for BAZG employees";
    private static final String NE_EMPLOYEE_CONTROL_OFFICE_MESSAGE = "only control office CDFC is allowed for NE employees";
    private static final String NE_EMPLOYEE_FEE_RUBRIC_MESSAGE = "for NE employees only fee rubric HALLMARKING is allowed";
    private static final String EXTERNAL_RECIPIENT_MESSAGE = "external recipient is not supported for BAZG control offices";

    private static final CreateManualInvoiceItemUseCase.Input.ExternalRecipient EXTERNAL_RECIPIENT =
            new CreateManualInvoiceItemUseCase.Input.ExternalRecipient("Max Muster", "Bahnhofstrasse", "12a", "Bern", "3003", "CH", "de");

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void whenBazgEmployeeWithCdfc_thenViolation() {
        assertThat(violationMessages(input("bp_001", ControlOffice.CDFC, null, true, FeeRubric.HALLMARKING)))
                .containsExactly(BAZG_EMPLOYEE_CONTROL_OFFICE_MESSAGE);
    }

    @Test
    void whenBazgEmployeeWithBiecAndOtherFeeRubric_thenNoViolation() {
        assertThat(violationMessages(input("bp_001", ControlOffice.BIEC, null, true, FeeRubric.ANALYSIS_AND_EXPERTISE_WITH_VAT)))
                .isEmpty();
    }

    @Test
    void whenNeEmployeeWithOfficeOtherThanCdfc_thenViolation() {
        assertThat(violationMessages(input("bp_001", ControlOffice.BIEC, null, false, FeeRubric.HALLMARKING)))
                .containsExactly(NE_EMPLOYEE_CONTROL_OFFICE_MESSAGE);
    }

    @Test
    void whenNeEmployeeWithCdfcAndHallmarking_thenNoViolation() {
        assertThat(violationMessages(input("bp_001", ControlOffice.CDFC, null, false, FeeRubric.HALLMARKING)))
                .isEmpty();
    }

    @Test
    void whenNeEmployeeWithOtherFeeRubric_thenViolation() {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                "bp_001", "MANUAL-2025-001",
                List.of(
                        new CreateManualInvoiceItemUseCase.Input.Position(FeeRubric.HALLMARKING, BigDecimal.TEN),
                        new CreateManualInvoiceItemUseCase.Input.Position(FeeRubric.ANALYSIS_AND_EXPERTISE_WITH_VAT, BigDecimal.TEN)),
                ControlOffice.CDFC, null, false);

        assertThat(violationMessages(input)).containsExactly(NE_EMPLOYEE_FEE_RUBRIC_MESSAGE);
    }

    @Test
    void whenExternalRecipientForBazgOffice_thenViolation() {
        assertThat(violationMessages(input(null, ControlOffice.BIEC, EXTERNAL_RECIPIENT, true, FeeRubric.HALLMARKING)))
                .containsExactly(EXTERNAL_RECIPIENT_MESSAGE);
    }

    @Test
    void whenExternalRecipientForNeOffice_thenNoViolation() {
        assertThat(violationMessages(input(null, ControlOffice.CDFC, EXTERNAL_RECIPIENT, false, FeeRubric.HALLMARKING)))
                .isEmpty();
    }

    private static CreateManualInvoiceItemUseCase.Input input(final String businessPartnerId, final ControlOffice controlOffice,
                                                              final CreateManualInvoiceItemUseCase.Input.ExternalRecipient externalRecipient,
                                                              final boolean isBazgEmployee, final FeeRubric feeRubric) {
        return new CreateManualInvoiceItemUseCase.Input(
                businessPartnerId, "MANUAL-2025-001",
                List.of(new CreateManualInvoiceItemUseCase.Input.Position(feeRubric, BigDecimal.TEN)),
                controlOffice, externalRecipient, isBazgEmployee);
    }

    private static List<String> violationMessages(final CreateManualInvoiceItemUseCase.Input input) {
        return validator.validate(input).stream()
                .map(ConstraintViolation::getMessage)
                .toList();
    }
}
