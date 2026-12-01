package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface UpdateComplaintFeeHoursUseCase {

    void process(@NotNull UUID orderId);
}
