package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysispositionfee;

import ch.admin.bazg.prezius.billing.api.ui.api.UpdateAnAnalysisPositionFeeApi;
import ch.admin.bazg.prezius.billing.api.ui.model.UpdateAnalysisPositionFeeFeeRequestDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateAnalysisPositionOverridePriceUseCase;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class UpdateAnalysisPositionFeeUiRestController implements UpdateAnAnalysisPositionFeeApi {

    private final UpdateAnalysisPositionOverridePriceUseCase updateAnalysisPositionOverridePriceUseCase;
    private final PreziusAuthorizationService preziusAuthorizationService;

    @Override
    @PreAuthorize("hasRoleForAllPartners('billing', 'update')")
    public ResponseEntity<Void> updateAnalysisPositionFee(final UUID orderId, final UUID positionId, final UpdateAnalysisPositionFeeFeeRequestDto requestDto) {
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "update");
        updateAnalysisPositionOverridePriceUseCase.update(orderId, positionId, requestDto.getOverridePrice(), authorizationInfo);
        return ResponseEntity.noContent().build();
    }
}
