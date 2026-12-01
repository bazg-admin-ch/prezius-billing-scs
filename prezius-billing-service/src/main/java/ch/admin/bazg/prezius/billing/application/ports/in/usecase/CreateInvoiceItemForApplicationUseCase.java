package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface CreateInvoiceItemForApplicationUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID applicationId,
            @NotEmpty String applicationBusinessId,
            @NotNull RegistrationDetailType registrationDetailType,
            @NotNull ApplicationType applicationType,
            @NotEmpty String businessPartnerId
    ) {

    }
}
