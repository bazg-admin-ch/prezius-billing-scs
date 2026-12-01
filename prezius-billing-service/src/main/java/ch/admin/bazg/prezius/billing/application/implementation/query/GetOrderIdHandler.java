package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetOrderIdQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class GetOrderIdHandler implements GetOrderIdQuery {

    private final GetHallmarkingFeePort getHallmarkingFeePort;
    private final GetAnalysisFeePort getAnalysisFeePort;

    @Override
    @Cacheable("orderIds")
    public UUID getByOrderBusinessId(final OrderType orderType, final String orderBusinessId) {
        return switch (orderType) {
            case HALLMARKING -> findHallmarkingOrderId(orderBusinessId);
            case ANALYSIS -> findAnalysisOrderId(orderBusinessId);
            default -> throw new PreziusValidationException("invalid order type %s".formatted(orderType));
        };
    }

    private UUID findHallmarkingOrderId(final String orderBusinessId) {
        return getHallmarkingFeePort.getByOrderBusinessId(orderBusinessId)
                                    .map(HallmarkingFee::getOrderId)
                                    .orElseThrow(() -> new FeeNotFoundException("orderBusinessId", orderBusinessId));
    }

    private UUID findAnalysisOrderId(final String orderBusinessId) {
        return getAnalysisFeePort.getByOrderBusinessId(orderBusinessId)
                                 .map(AnalysisFee::getOrderId)
                                 .orElseThrow(() -> new FeeNotFoundException("orderBusinessId", orderBusinessId));
    }
}
