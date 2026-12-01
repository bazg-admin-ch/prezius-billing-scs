package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisfee;

import ch.admin.bazg.prezius.billing.api.ui.api.UpdateAnAnalysisFeeApi;
import ch.admin.bazg.prezius.billing.api.ui.model.UpdateAnalysisFeeRequestBodyUiRestDto;
import ch.admin.bazg.prezius.billing.api.ui.model.UpdateAnalysisFeeResponseBodyUiRestDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateAnalysisFeePackingHoursUseCase;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class UpdateAnalysisFeeUiRestController implements UpdateAnAnalysisFeeApi {

    private final UpdateAnalysisFeePackingHoursUseCase updateAnalysisFeePackingHoursUseCase;
    private final AnalysisFeeUiRestDtoMapper analysisFeeUiRestDtoMapper;
    private final PreziusAuthorizationService preziusAuthorizationService;

    @Override
    @PreAuthorize("hasRole('billing', 'update')")
    public ResponseEntity<UpdateAnalysisFeeResponseBodyUiRestDto> updateAnalysisFee(UUID orderId, UpdateAnalysisFeeRequestBodyUiRestDto updateAnalysisFeeRequestBodyUiRestDto) {
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "update");
        final var result = updateAnalysisFeePackingHoursUseCase.update(orderId, updateAnalysisFeeRequestBodyUiRestDto.getPackingFeeHours(), authorizationInfo);
        return ResponseEntity.ok(analysisFeeUiRestDtoMapper.toResponseBodyDto(result));
    }
}
