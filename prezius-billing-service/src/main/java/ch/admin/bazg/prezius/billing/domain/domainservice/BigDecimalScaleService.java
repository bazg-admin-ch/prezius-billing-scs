package ch.admin.bazg.prezius.billing.domain.domainservice;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class BigDecimalScaleService {

    public static BigDecimal scaleTwoDigits(final BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
