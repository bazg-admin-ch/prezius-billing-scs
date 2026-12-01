package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.order;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.common.dto.HallmarkingOrderPublicRestDto;
import ch.admin.bazg.prezius.common.orderPublicApiClient.PreziusOrderPublicApiClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Profile("!mock-restclient")
@RequiredArgsConstructor
class HallmarkingOrderRestApiAdapter implements GetHallmarkingOrderPort {

    private final PreziusOrderPublicApiClient orderPublicApiClient;
    private final PublicHallmarkingOrderResponseDtoMapper responseDtoMapper;

    @Override
    public HallmarkingOrder getById(final UUID orderId) {
        final HallmarkingOrderPublicRestDto responseDto = orderPublicApiClient.fetchHallmarkingOrderById(orderId);
        return responseDtoMapper.toModel(responseDto);
    }
}
