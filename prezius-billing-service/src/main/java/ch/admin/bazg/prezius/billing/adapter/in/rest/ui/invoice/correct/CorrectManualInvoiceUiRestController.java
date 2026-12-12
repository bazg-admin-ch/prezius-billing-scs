package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.correct;

import ch.admin.bazg.prezius.billing.api.ui.api.ManualInvoiceCorrectionsApi;
import ch.admin.bazg.prezius.billing.api.ui.model.CorrectManualInvoiceRequestDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CorrectManualInvoiceUseCase;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Slf4j
class CorrectManualInvoiceUiRestController implements ManualInvoiceCorrectionsApi {

    private final CorrectManualInvoiceUseCase correctManualInvoiceUseCase;
    private final PreziusAuthorizationService preziusAuthorizationService;
    private final CorrectManualInvoiceRequestMapper requestMapper;

    @Override
    @PreAuthorize("hasRoleForAllPartners('billing', 'correct')")
    public ResponseEntity<Void> correctManualInvoice(
            final UUID invoiceId,
            final CorrectManualInvoiceRequestDto requestDto) {

        final AuthorizationInfo authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "correct");
        correctManualInvoiceUseCase.process(
                requestMapper.toUseCaseInput(invoiceId, requestDto, authorizationInfo, isBazgEmployee(authorizationInfo)));

        return ResponseEntity.accepted().build();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleMethodArgumentNotValidException(
            final MethodArgumentNotValidException exception) {
        log.info("REST call error: ", exception);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(exception.getMessage());
    }

    private static boolean isBazgEmployee(final AuthorizationInfo authorizationInfo) {
        final boolean isNeOnlyEmployee = !authorizationInfo.canAccessAll()
                && authorizationInfo.allowedTenants().contains(Tenant.NE)
                && !authorizationInfo.allowedTenants().contains(Tenant.BAZG);
        return !isNeOnlyEmployee;
    }
}
