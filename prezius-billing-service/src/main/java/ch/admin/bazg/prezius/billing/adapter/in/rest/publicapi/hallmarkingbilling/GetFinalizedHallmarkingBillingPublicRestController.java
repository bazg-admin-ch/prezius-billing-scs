package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedHallmarkingBillingQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "PUBLIC API of billing", description = "The PUBLIC API for getting billing informations")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@Validated
class GetFinalizedHallmarkingBillingPublicRestController {

    private final GetFinalizedHallmarkingBillingQuery getFinalizedHallmarkingBillingQuery;
    private final GetFinalizedHallmarkingBillingResponseMapper responseMapper;

    @Operation(summary = "The endpoint provides a fee summary for an order")
    @GetMapping(value = "/hallmarking-orders/{orderId}/billings", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRoleForAllPartners('', 'billing', 'read')")
    public ResponseEntity<GetFinalizedHallmarkingBillingResponseDto> getBilling(@PathVariable UUID orderId) {

        final GetFinalizedHallmarkingBillingQuery.Output result = getFinalizedHallmarkingBillingQuery.getByOrder(orderId);
        return ResponseEntity.ok(responseMapper.toResponseDto(result));
    }
}
