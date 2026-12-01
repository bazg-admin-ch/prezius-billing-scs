package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;

@Validated
public interface CreateMonthlyInvoicesUseCase {

    void processUntilCutoffDate(@NotNull LocalDateTime cutoffDate);

    void processAll();
}
