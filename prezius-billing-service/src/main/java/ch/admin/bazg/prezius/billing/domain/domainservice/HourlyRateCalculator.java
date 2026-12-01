package ch.admin.bazg.prezius.billing.domain.domainservice;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class HourlyRateCalculator {

    public static BigDecimal calculateFee(final BigDecimal rate, final BigDecimal hours) {
        final BigDecimal hoursRounded = roundQuarterUp(hours);
        final BigDecimal notScaled = hoursRounded
                .multiply(rate);
        return BigDecimalScaleService.scaleTwoDigits(notScaled);
    }

    private static BigDecimal roundQuarterUp(final BigDecimal value) {
        final BigDecimal quarter = new BigDecimal("0.25");
        return value.divide(quarter).setScale(0, RoundingMode.UP).multiply(quarter).setScale(2, RoundingMode.FLOOR);
    }


}
