package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisFeeHoursPort;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GenerateAnalysisPositionInfoService {

    private final GetAnalysisFeeHoursPort getAnalysisFeeHoursPort;

    public List<AnalysisPositionInfo> generate(final AnalysisOrder order, final AnalysisFee analysisFee) {
        final Map<UUID, BigDecimal> analysisFeeHoursByPositionMap = getAnalysisFeeHoursPort.getAnalysisFeeHoursPerPosition(order.orderId());
        return generate(order, analysisFee, analysisFeeHoursByPositionMap);
    }

    public List<AnalysisPositionInfo> generate(
            final AnalysisOrder order,
            final AnalysisFee analysisFee,
            final Map<UUID, BigDecimal> analysisFeeHoursByPositionMap) {
        return order.positions().stream()
                .map(position -> this.mapToSingleInfoItem(position, analysisFee, analysisFeeHoursByPositionMap))
                .toList();
    }

    private AnalysisPositionInfo mapToSingleInfoItem(
            final AnalysisPosition position,
            final AnalysisFee analysisFee,
            final Map<UUID, BigDecimal> analysisFeeHoursByPositionMap) {
        final BigDecimal analysisFeeHours = analysisFeeHoursByPositionMap.getOrDefault(position.id(), BigDecimal.ZERO);
        return analysisFee.getPositionFeeByPositionId(position.id())
                .map(AnalysisPositionFee::getOverridePrice)
                .map(overridePrice -> new AnalysisPositionInfo(position, analysisFeeHours, overridePrice))
                .orElseGet(() -> AnalysisPositionInfo.createWithoutOverridePrice(position, analysisFeeHours));
    }
}
