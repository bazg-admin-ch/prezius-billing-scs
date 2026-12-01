package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.application.service.GenerateAnalysisBillingService;
import ch.admin.bazg.prezius.billing.application.service.GenerateHallmarkingBillingService;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.UnknownOrderTypeException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.order.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class GenerateBillingService {

    private final GenerateHallmarkingBillingService generateHallmarkingBillingService;
    private final GenerateAnalysisBillingService generateAnalysisBillingService;

    private final GetHallmarkingFeePort getHallmarkingFeePort;
    private final GetAnalysisFeePort getAnalysisFeePort;

    public Billing generate(final Order order) {
        if (order instanceof final HallmarkingOrder hallmarkingOrder) {
            return this.generateHallmarkingBilling(hallmarkingOrder);
        } else if (order instanceof final AnalysisOrder analysisOrder) {
            return this.generateAnalysisBilling(analysisOrder);
        } else {
            throw new UnknownOrderTypeException("businessId", order.orderBusinessId());
        }
    }

    private HallmarkingBilling generateHallmarkingBilling(final HallmarkingOrder order) {
        final HallmarkingFee hallmarkingFee = getHallmarkingFeePort.getByOrderId(order.orderId())
                                                        .orElseThrow(() -> new FeeNotFoundException("orderId", order.orderId().toString()));
        return generateHallmarkingBillingService.generate(order, hallmarkingFee);
    }

    private AnalysisBilling generateAnalysisBilling(final AnalysisOrder order) {
        final AnalysisFee analysisFee = getAnalysisFeePort.getByOrderIdWithFetchedPositionFees(order.orderId())
                                                  .orElseThrow(() -> new FeeNotFoundException("orderId", order.orderId().toString()));
        return generateAnalysisBillingService.generate(order, analysisFee);
    }
}
