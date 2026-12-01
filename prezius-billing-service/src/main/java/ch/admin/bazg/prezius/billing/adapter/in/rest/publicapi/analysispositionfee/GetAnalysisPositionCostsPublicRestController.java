package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysispositionfee;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisPositionCostsQuery;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@Tag(name = "PUBLIC API of AnalysisPositionFee")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
class GetAnalysisPositionCostsPublicRestController {

    private final GetAnalysisPositionCostsQuery getAnalysisPositionCostsQuery;
    private final GetAnalysisPositionCostsRestResponseMapper responseMapper;

    @Operation(summary = "The endpoint provides a fee summary for an order")
    @GetMapping(value = "/analysis-positions/{positionId}/costs", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRoleForAllPartners('', 'billing', 'read')")
    public ResponseEntity<GetAnalysisPositionCostsResponseDto> getBilling(
            @PathVariable final UUID positionId,
            @RequestParam(name = "fee-hours") final BigDecimal feeHours,
            @RequestParam(name = "analysis-type") final AnalysisType analysisType,
            @RequestParam(name = "analysis-option", required = false) final AnalysisOption analysisOption,
            @RequestParam(name = "arbitrary-analysis-needed", required = false) final boolean arbitraryAnalysisNeeded,
            @RequestParam(name = "au", required = false) final boolean au,
            @RequestParam(name = "ag", required = false) final boolean ag,
            @RequestParam(name = "pt", required = false) final boolean pt,
            @RequestParam(name = "pd", required = false) final boolean pd
            ) {

        final var input = new GetAnalysisPositionCostsQuery.Input(
                positionId, feeHours,
                analysisType, arbitraryAnalysisNeeded,
                analysisOption,
                ag, au,
                pt, pd
        );
        final var result = getAnalysisPositionCostsQuery.getByPositionId(input);
        return ResponseEntity.ok(responseMapper.toResponseDto(result));
    }
}
