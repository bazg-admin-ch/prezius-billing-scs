package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import org.springframework.validation.annotation.Validated;

@Validated
public interface CancelExpiredInvoicesUseCase {
    void process();
}

