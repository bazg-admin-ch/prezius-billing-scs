package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.order;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.common.dto.AnalysisOrderPublicRestDto;
import ch.admin.bazg.prezius.common.orderPublicApiClient.PreziusOrderPublicApiClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Profile("!mock-restclient")
@RequiredArgsConstructor
class AnalysisOrderRestApiAdapter implements GetAnalysisOrderPort {

    private final PreziusOrderPublicApiClient orderPublicApiClient;
    private final AnalysisOrderResponseDtoMapper analysisOrderResponseDtoMapper;

    @Override
    public AnalysisOrder getById(final UUID orderId) {
        final AnalysisOrderPublicRestDto responseDto = orderPublicApiClient.fetchAnalysisOrderById(orderId);
        return analysisOrderResponseDtoMapper.toAnalysisOrder(responseDto);
    }
}
