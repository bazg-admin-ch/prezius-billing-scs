package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysisbilling;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedAnalysisBillingQuery;
import ch.admin.bazg.prezius.common.dto.AnalysisBillingPublicRestDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "PUBLIC API of analysis billing", description = "The PUBLIC API for getting analysis billing informations")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
class GetFinalizedAnalysisBillingPublicRestController {

    private final GetFinalizedAnalysisBillingQuery getFinalizedAnalysisBillingQuery;
    private final GetAnalysisBillingPublicRestResponseMapper responseMapper;

    @Operation(summary = "The endpoint provides a fee summary for an order")
    @GetMapping(value = "/analysis-orders/{orderId}/billings", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRoleForAllPartners('', 'billing', 'read')")
    public ResponseEntity<AnalysisBillingPublicRestDto> getBilling(@PathVariable final UUID orderId) {

        final GetFinalizedAnalysisBillingQuery.Output result = getFinalizedAnalysisBillingQuery.getByOrderId(orderId);
        return ResponseEntity.ok(responseMapper.toResponseDto(result));
    }
}
