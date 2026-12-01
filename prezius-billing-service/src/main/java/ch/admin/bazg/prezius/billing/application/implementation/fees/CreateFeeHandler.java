package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateFeeUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@Transactional
@Slf4j
@RequiredArgsConstructor
class CreateFeeHandler implements CreateFeeUseCase {

    private final GetAnalysisOrderPort getAnalysisOrderPort;
    private final StoreAnalysisFeePort storeAnalysisFeePort;
    private final GetHallmarkingOrderPort getHallmarkingOrderPort;
    private final StoreHallmarkingFeePort storeHallmarkingFeePort;
    private final GetHallmarkingFeePort getHallmarkingFeePort;
    private final GetAnalysisFeePort getAnalysisFeePort;

    @Override
    public void process(final OrderType orderType, final UUID orderId) {
        switch (orderType) {
            case HALLMARKING -> createHallmarkingFee(orderId);
            case ANALYSIS -> createAnalysisFee(orderId);
        }
    }

    private void createHallmarkingFee(final UUID orderId) {
        if (getHallmarkingFeePort.getByOrderId(orderId).isPresent()) {
            log.info("No HallmarkingFee created for order {} because it already exists", orderId);
            return;
        }
        final var hallmarkingOrder = getHallmarkingOrderPort.getById(orderId);
        final var newHallmarkingFee = HallmarkingFee.createNew(hallmarkingOrder.orderBusinessId(), hallmarkingOrder.orderId(), hallmarkingOrder.controlOffice());
        storeHallmarkingFeePort.store(newHallmarkingFee);
        log.info("HallmarkingFee created for order {}", hallmarkingOrder.orderBusinessId());
    }

    private void createAnalysisFee(final UUID orderId) {
        if (getAnalysisFeePort.getByOrderIdWithFetchedPositionFees(orderId).isPresent()) {
            log.info("No AnalysisFee created for order {} because it already exists", orderId);
            return;
        }
        final var analysisOrder = getAnalysisOrderPort.getById(orderId);
        final var newAnalysisFee = AnalysisFee.createNew(analysisOrder.orderBusinessId(), analysisOrder.orderId(), analysisOrder.controlOffice());
        storeAnalysisFeePort.store(newAnalysisFee);
        log.info("AnalysisFee created for order {}", analysisOrder.orderBusinessId());
    }

}
