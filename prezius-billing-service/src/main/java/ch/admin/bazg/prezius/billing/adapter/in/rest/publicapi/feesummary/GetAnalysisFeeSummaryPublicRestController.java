package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.publicapi.api.GetAnalysisFeeSummaryApi;
import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisFeeSummaryRequestDto;
import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisFeeSummaryResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GetAnalysisFeeSummaryPublicRestController implements GetAnalysisFeeSummaryApi {

    private final InputForCalculationAnalysisFeeSummaryPublicRestDtoMapper inputForCalculationAnalysisFeeSummaryPublicRestDtoMapper;
    private final AnalysisFeeSummaryPublicRestDtoMapper analysisFeeSummaryPublicRestDtoMapper;
    private final GetAnalysisFeeSummaryQuery getAnalysisFeeSummaryQuery;

    @Override
    @PreAuthorize("hasRoleForAllPartners('', 'billing', 'read')")
    public ResponseEntity<AnalysisFeeSummaryResponseDto> createAnalysisFeeSummary(final AnalysisFeeSummaryRequestDto analysisFeeSummaryRequestDto) {
        final GetAnalysisFeeSummaryQuery.Input input = this.inputForCalculationAnalysisFeeSummaryPublicRestDtoMapper.toInput(analysisFeeSummaryRequestDto);
        final GetAnalysisFeeSummaryQuery.Output billing = this.getAnalysisFeeSummaryQuery.get(input);
        return ResponseEntity.ok(this.analysisFeeSummaryPublicRestDtoMapper.toFeeSummaryDto(billing));
    }

}
