package ch.admin.bazg.prezius.billing.domain.valueobjects;

import java.math.BigDecimal;

public record AnalysisFeesPerMetal(
        BigDecimal auFee,
        BigDecimal agFee,
        BigDecimal pdFee,
        BigDecimal ptFee
) {

    public static AnalysisFeesPerMetal createEmpty() {
        return new AnalysisFeesPerMetal(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
