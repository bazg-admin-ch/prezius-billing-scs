package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisbilling;

import ch.admin.bazg.prezius.billing.api.ui.api.GetAnalysisBillingApi;
import ch.admin.bazg.prezius.billing.api.ui.model.GetAnalysisBillingResponseDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisBillingsQuery;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class GetAnalysisBillingUiRestController implements GetAnalysisBillingApi {

    private final GetAnalysisBillingsQuery getAnalysisBillingsQuery;
    private final GetAnalysisBillingResponseMapper responseMapper;
    private final PreziusAuthorizationService preziusAuthorizationService;

    @Override
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<GetAnalysisBillingResponseDto> getAnalysisBilling(final UUID orderId) {
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "read");
        final var result = getAnalysisBillingsQuery.getByOrderId(orderId, authorizationInfo);
        return ResponseEntity.ok(responseMapper.toResponseDto(result));
    }
}
