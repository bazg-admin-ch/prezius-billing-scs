package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingfee;

import ch.admin.bazg.prezius.billing.api.ui.api.UpdateHallmarkingFeeApi;
import ch.admin.bazg.prezius.billing.api.ui.model.HallmarkingFeeUpdateRequestDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateHallmarkingFeeUseCase;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;


@RestController
@RequiredArgsConstructor
class UpdateHallmarkingFeeUiRestController implements UpdateHallmarkingFeeApi {

    private final UpdateHallmarkingFeeUseCase updateHallmarkingFeeUseCase;
    private final PreziusAuthorizationService preziusAuthorizationService;
    private final HallmarkingFeeModelMapper mapper;

    @Override
    @PreAuthorize("hasRole('billing', 'update')")
    public ResponseEntity<Void> update(final UUID orderId, final HallmarkingFeeUpdateRequestDto hallmarkingFeeUpdateRequestDto) {
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "update");
        final var updatedHallmarkingFee = mapper.toModel(hallmarkingFeeUpdateRequestDto);
        updateHallmarkingFeeUseCase.process(orderId, updatedHallmarkingFee, authorizationInfo);
        return ResponseEntity.ok().build();
    }
}
