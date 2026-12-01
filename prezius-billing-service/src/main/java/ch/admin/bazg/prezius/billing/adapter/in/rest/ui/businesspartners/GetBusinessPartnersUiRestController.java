 package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.businesspartners;

import ch.admin.bazg.prezius.billing.api.ui.api.BusinessPartnerApiApi;
import ch.admin.bazg.prezius.billing.api.ui.model.BusinessPartnerUiRestDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetBusinessPartnersQuery;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
class GetBusinessPartnersUiRestController implements BusinessPartnerApiApi {
    private final GetBusinessPartnersQuery getBusinessPartnersQuery;
    private final PreziusAuthorizationService preziusAuthorizationService;
    private final BusinessPartnerUiRestDtoMapper restDtoMapper;

    @Override
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<List<BusinessPartnerUiRestDto>> getBusinessPartners() {
        final AuthorizationInfo authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "read");
        return ResponseEntity.ok(restDtoMapper.toDtoList(getBusinessPartnersQuery.getBusinessPartners(authorizationInfo)));
    }
}