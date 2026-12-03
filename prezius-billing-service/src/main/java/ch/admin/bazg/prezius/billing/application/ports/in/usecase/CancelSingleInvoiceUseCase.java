package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import jakarta.validation.constraints.NotNull;
import org.springframework.lang.Nullable;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface CancelSingleInvoiceUseCase {

    void processByBillableId(
            @NotNull UUID billableId,
            @NotNull BillableKind billableKind,
            @Nullable String cancelReason);

    void processByInvoiceId(
            @NotNull UUID invoiceId,
            @Nullable String cancelReason,
            @NotNull AuthorizationInfo authorizationInfo);

    record Input(
            @NotNull UUID billableId,
            @NotNull BillableKind billableKind,
            @Nullable String cancelReason
    ) {
    }
}
