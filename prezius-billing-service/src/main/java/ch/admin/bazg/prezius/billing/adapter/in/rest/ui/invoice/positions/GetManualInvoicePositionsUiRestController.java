package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.positions;

import ch.admin.bazg.prezius.billing.api.ui.api.ManualInvoicePositionsApi;
import ch.admin.bazg.prezius.billing.api.ui.model.ManualInvoicePositionsResponseDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetManualInvoicePositionsQuery;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class GetManualInvoicePositionsUiRestController implements ManualInvoicePositionsApi {

    private final GetManualInvoicePositionsQuery getManualInvoicePositionsQuery;
    private final PreziusAuthorizationService preziusAuthorizationService;
    private final GetManualInvoicePositionsResponseMapper responseMapper;

    @Override
    @PreAuthorize("hasRoleForAllPartners('billing', 'correct')")
    public ResponseEntity<ManualInvoicePositionsResponseDto> getManualInvoicePositions(final UUID invoiceId) {
        final AuthorizationInfo authInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "correct");
        final GetManualInvoicePositionsQuery.Output output = getManualInvoicePositionsQuery.query(invoiceId, authInfo);
        return ResponseEntity.ok(responseMapper.toResponseDto(output));
    }
}
