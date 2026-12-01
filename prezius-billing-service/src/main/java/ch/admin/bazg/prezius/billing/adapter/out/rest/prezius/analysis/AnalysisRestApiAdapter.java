package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.analysis;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisFeeHoursPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Component
@Profile("!mock-restclient")
@RequiredArgsConstructor
class AnalysisRestApiAdapter implements GetAnalysisFeeHoursPort {

    @Qualifier("preziusAnalysisRestClient")
    private final RestClient restClient;

    @Override
    @Retryable
    public Map<UUID, BigDecimal> getAnalysisFeeHoursPerPosition(final UUID orderId) {
        return restClient
                .get()
                .uri(uriBuilder -> uriBuilder.path("/api/public/orders/{orderId}/positions/fee-hours")
                        .build(orderId.toString()))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<UUID, BigDecimal>>() {});
    }

}
