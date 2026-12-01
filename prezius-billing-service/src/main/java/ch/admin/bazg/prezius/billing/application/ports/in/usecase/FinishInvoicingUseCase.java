package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface FinishInvoicingUseCase {

    void processInvoiceUploaded(@NotNull UUID invoiceId, @NotBlank String preziusInputFileId);
    void processSalesOrderCreated(@NotNull UUID salesOrderId, @NotBlank String salesDocumentId);
}
