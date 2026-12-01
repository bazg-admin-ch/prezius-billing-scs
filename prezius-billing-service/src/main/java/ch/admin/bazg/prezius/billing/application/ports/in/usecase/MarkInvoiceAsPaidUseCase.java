package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;

@Validated
public interface MarkInvoiceAsPaidUseCase {

    void process(@Valid @NotEmpty String externalInvoiceId, @NotNull LocalDateTime paidAt);

}

