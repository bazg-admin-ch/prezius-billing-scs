package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.urls;

import ch.admin.bazg.prezius.billing.api.ui.api.ServiceUrlsUiApiApi;
import ch.admin.bazg.prezius.billing.api.ui.model.ServiceUrlsResponseDto;
import ch.admin.bazg.prezius.billing.properties.PreziusServicesUrlProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GetServiceUrlsUiRestController implements ServiceUrlsUiApiApi {
    private final PreziusServicesUrlProperties preziusServicesUrlProperties;

    @Override
    public ResponseEntity<ServiceUrlsResponseDto> getServiceUrls() {
        return ResponseEntity.ok(new ServiceUrlsResponseDto()
                .preziusAnalysisServiceBaseUrl(preziusServicesUrlProperties.analysisServiceRootUrl().toString())
                .preziusOrderServiceBaseUrl(preziusServicesUrlProperties.orderServiceRootUrl().toString())
                .preziusReportingServiceBaseUrl(preziusServicesUrlProperties.reportingServiceRootUrl().toString())
                .preziusApplicationServiceBaseUrl(preziusServicesUrlProperties.applicationServiceRootUrl().toString())
                .preziusMatchmakingServiceBaseUrl(preziusServicesUrlProperties.matchmakingServiceRootUrl().toString())
                .preziusRegisterServiceBaseUrl(preziusServicesUrlProperties.registerServiceRootUrl().toString())
                .preziusAuditServiceBaseUrl(preziusServicesUrlProperties.auditServiceRootUrl().toString()));
    }
}