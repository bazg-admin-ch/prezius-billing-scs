package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.cancel;

import ch.admin.bazg.prezius.billing.api.ui.api.InvoiceApi;
import ch.admin.bazg.prezius.billing.api.ui.model.CancelInvoiceRequest;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelSingleInvoiceUseCase;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class CancelInvoiceTransitionUiRestController implements InvoiceApi {

    private final CancelSingleInvoiceUseCase cancelSingleInvoiceUseCase;
    private final PreziusAuthorizationService preziusAuthorizationService;

    @Override
    @PreAuthorize("hasRoleForAllPartners('billing', 'correct')")
    public ResponseEntity<Void> cancelInvoice(final UUID invoiceId, final CancelInvoiceRequest requestDto) {
        final String reason = requestDto != null ? requestDto.getReason() : null;
        cancelSingleInvoiceUseCase.processByInvoiceId(invoiceId, reason, preziusAuthorizationService.generateAuthorizationInfo("billing", "correct"));
        return ResponseEntity.noContent().build();
    }
}
