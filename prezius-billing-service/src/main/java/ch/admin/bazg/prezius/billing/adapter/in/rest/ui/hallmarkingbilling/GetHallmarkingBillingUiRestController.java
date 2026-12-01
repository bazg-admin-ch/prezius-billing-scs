package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.api.ui.api.GetHallmarkingBillingApi;
import ch.admin.bazg.prezius.billing.api.ui.model.GetHallmarkingBillingResponseDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingBillingQuery;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Validated
class GetHallmarkingBillingUiRestController implements GetHallmarkingBillingApi {

    private final GetHallmarkingBillingQuery getHallmarkingBillingQuery;
    private final GetHallmarkingBillingResponseMapper responseMapper;
    private final PreziusAuthorizationService preziusAuthorizationService;

    @Override
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<GetHallmarkingBillingResponseDto> getHallmarkingBilling(UUID orderId) {
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "read");
        final var result = getHallmarkingBillingQuery.getOrCalculateByOrder(orderId, authorizationInfo);
        return ResponseEntity.ok(responseMapper.toResponseDto(result));
    }
}
