package ch.admin.bazg.prezius.billing.domain.valueobjects;

import java.math.BigDecimal;

public record AnalysisPositionInfo(AnalysisPosition position, BigDecimal timeTaken, BigDecimal overridePrice) {

    public static AnalysisPositionInfo createWithoutOverridePrice(final AnalysisPosition position, final BigDecimal timeTaken) {
        return new AnalysisPositionInfo(position, timeTaken, null);
    }
}
