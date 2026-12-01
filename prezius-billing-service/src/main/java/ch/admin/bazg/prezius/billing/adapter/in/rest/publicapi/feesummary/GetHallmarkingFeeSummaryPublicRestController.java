package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.publicapi.api.GetHallmarkingFeeSummaryApi;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingFeeSummaryRequestDto;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingFeeSummaryResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GetHallmarkingFeeSummaryPublicRestController implements GetHallmarkingFeeSummaryApi {

    private final InputForCalculationHallmarkingFeeSummaryPublicRestDtoMapper inputForCalculationHallmarkingFeeSummaryPublicRestDtoMapper;
    private final HallmarkingFeeSummaryPublicRestDtoMapper hallmarkingFeeSummaryPublicRestDtoMapper;
    private final GetHallmarkingFeeSummaryQuery getHallmarkingFeeSummaryQuery;

    @Override
    @PreAuthorize("hasRoleForAllPartners('', 'billing', 'read')")
    public ResponseEntity<HallmarkingFeeSummaryResponseDto> createHallmarkingFeeSummary(final HallmarkingFeeSummaryRequestDto hallmarkingFeeSummaryRequestDto) {
        final GetHallmarkingFeeSummaryQuery.Input input = this.inputForCalculationHallmarkingFeeSummaryPublicRestDtoMapper.toInput(hallmarkingFeeSummaryRequestDto);
        final GetHallmarkingFeeSummaryQuery.Output output = this.getHallmarkingFeeSummaryQuery.get(input);
        return ResponseEntity.ok(this.hallmarkingFeeSummaryPublicRestDtoMapper.toFeeSummaryDto(output));
    }
}
