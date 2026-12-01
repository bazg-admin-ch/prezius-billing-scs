package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface CreateInvoiceItemForRegistrationUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID registrationId,
            @NotBlank String registrationBusinessId,
            @NotNull RegistrationDetailType registrationDetailType,
            @NotBlank String businessPartnerId,
            @NotNull List<RegistrationReference> businessPartnerRegistrationsReferences
    ) {

    }

    record RegistrationReference(
            @NotNull UUID registrationId,
            @NotNull RegistrationDetailType registrationDetailType
    ) {

    }
}
