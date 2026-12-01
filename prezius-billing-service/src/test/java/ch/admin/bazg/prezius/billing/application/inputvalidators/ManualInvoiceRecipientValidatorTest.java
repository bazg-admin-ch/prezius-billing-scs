package ch.admin.bazg.prezius.billing.application.inputvalidators;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateManualInvoiceItemUseCase;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ManualInvoiceRecipientValidatorTest {

    private static final CreateManualInvoiceItemUseCase.Input.ExternalRecipient EXTERNAL_RECIPIENT =
            new CreateManualInvoiceItemUseCase.Input.ExternalRecipient("Max Muster", "Bahnhofstrasse", "12a", "Bern", "3003", "CH", "de");

    private final ManualInvoiceRecipientValidator validatorUnderTest = new ManualInvoiceRecipientValidator();

    @Test
    void whenOnlyBusinessPartnerId_thenValid() {
        assertThat(isValid("bp_001", null)).isTrue();
    }

    @Test
    void whenOnlyExternalRecipient_thenValid() {
        assertThat(isValid(null, EXTERNAL_RECIPIENT)).isTrue();
    }

    @Test
    void whenBusinessPartnerIdAndExternalRecipient_thenInvalid() {
        assertThat(isValid("bp_001", EXTERNAL_RECIPIENT)).isFalse();
    }

    @Test
    void whenNeitherBusinessPartnerIdNorExternalRecipient_thenInvalid() {
        assertThat(isValid(null, null)).isFalse();
    }

    @Test
    void whenBlankBusinessPartnerIdAndExternalRecipient_thenValid() {
        assertThat(isValid("  ", EXTERNAL_RECIPIENT)).isTrue();
    }

    @Test
    void whenBlankBusinessPartnerIdWithoutExternalRecipient_thenInvalid() {
        assertThat(isValid("  ", null)).isFalse();
    }

    @Test
    void whenInputIsNull_thenValid() {
        assertThat(validatorUnderTest.isValid(null, null)).isTrue();
    }

    private boolean isValid(final String businessPartnerId, final CreateManualInvoiceItemUseCase.Input.ExternalRecipient externalRecipient) {
        final var input = new CreateManualInvoiceItemUseCase.Input(
                businessPartnerId, "MANUAL-2025-001", List.of(), ControlOffice.CDFC, externalRecipient, false);
        return validatorUnderTest.isValid(input, null);
    }
}
