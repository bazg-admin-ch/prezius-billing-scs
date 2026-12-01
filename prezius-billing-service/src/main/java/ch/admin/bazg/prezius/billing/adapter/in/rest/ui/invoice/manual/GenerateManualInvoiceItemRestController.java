package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.manual;

import ch.admin.bazg.prezius.billing.api.ui.api.ManualInvoiceApi;
import ch.admin.bazg.prezius.billing.api.ui.model.CreateManualInvoiceItemRequest;
import ch.admin.bazg.prezius.billing.api.ui.model.ExternalInvoiceRecipientRequestDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateManualInvoiceItemUseCase;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GenerateManualInvoiceItemRestController implements ManualInvoiceApi {

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final CreateManualInvoiceItemUseCase createManualInvoiceItemUseCase;
    private final ManualInvoiceControlOfficeMapper controlOfficeMapper;


    @Override
    @PreAuthorize("hasRoleForAllPartners('billing', 'update')")
    public ResponseEntity<Void> createManualInvoiceItem(final CreateManualInvoiceItemRequest createManualInvoiceItemRequest) {
        final var positions = createManualInvoiceItemRequest.getPositions().stream()
                .map(p -> new CreateManualInvoiceItemUseCase.Input.Position(
                        FeeRubric.valueOf(p.getFeeRubric().name()),
                        p.getCostNoVat()
                ))
                .toList();
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "update");
        createManualInvoiceItemUseCase.process(new CreateManualInvoiceItemUseCase.Input(
                createManualInvoiceItemRequest.getBusinessPartnerId(),
                createManualInvoiceItemRequest.getBillableBusinessId(),
                positions,
                controlOfficeMapper.toDomain(createManualInvoiceItemRequest.getControlOffice()),
                toExternalRecipient(createManualInvoiceItemRequest.getExternalRecipient()),
                isBazgEmployee(authorizationInfo)));
        return ResponseEntity.noContent().build();
    }

    private static CreateManualInvoiceItemUseCase.Input.ExternalRecipient toExternalRecipient(final ExternalInvoiceRecipientRequestDto externalRecipient) {
        if (externalRecipient == null) {
            return null;
        }
        return new CreateManualInvoiceItemUseCase.Input.ExternalRecipient(
                externalRecipient.getName(),
                externalRecipient.getAddressStreet(),
                externalRecipient.getAddressStreetNumber(),
                externalRecipient.getCity(),
                externalRecipient.getZipCode(),
                externalRecipient.getCountryCode(),
                externalRecipient.getCorrespondenceLanguage());
    }

    private static boolean isBazgEmployee(final AuthorizationInfo authorizationInfo) {
        final boolean isNeOnlyEmployee = !authorizationInfo.canAccessAll()
                && authorizationInfo.allowedTenants().contains(Tenant.NE)
                && !authorizationInfo.allowedTenants().contains(Tenant.BAZG);
        return !isNeOnlyEmployee;
    }
}
