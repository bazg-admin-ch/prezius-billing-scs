package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalAnalysisBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalHallmarkingBillingCosts;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.function.Function;

@Component
public class AdditionalBillingCostsGenerator {

    public AdditionalHallmarkingBillingCosts generateForHallmarking() {
        return this.generateForHallmarking(null);
    }

    public AdditionalAnalysisBillingCosts generateForAnalysis() {
        return this.generateForAnalysis(null);
    }

    public AdditionalHallmarkingBillingCosts generateForHallmarking(final Function<AdditionalHallmarkingBillingCosts.AdditionalHallmarkingBillingCostsBuilder,
            AdditionalHallmarkingBillingCosts.AdditionalHallmarkingBillingCostsBuilder> decorator) {
        final var additionalHallmarkingBillingCosts = new AdditionalHallmarkingBillingCosts(
                BigDecimal.ONE, BigDecimal.TWO,
                BigDecimal.valueOf(2.5), BigDecimal.valueOf(3.0),
                BigDecimal.valueOf(3.5), BigDecimal.valueOf(4.0),
                BigDecimal.valueOf(4.5), BigDecimal.valueOf(5.0),
                BigDecimal.valueOf(25.82)
                );
        if (decorator != null) {
            return decorator.apply(additionalHallmarkingBillingCosts.toBuilder()).build();
        }
        return additionalHallmarkingBillingCosts;
    }

    public AdditionalAnalysisBillingCosts generateForAnalysis(final Function<AdditionalAnalysisBillingCosts.AdditionalAnalysisBillingCostsBuilder,
            AdditionalAnalysisBillingCosts.AdditionalAnalysisBillingCostsBuilder> decorator) {
        final var additionalBillingCosts = new AdditionalAnalysisBillingCosts(
                BigDecimal.ONE, BigDecimal.TWO
        );
        if (decorator != null) {
            return decorator.apply(additionalBillingCosts.toBuilder()).build();
        }
        return additionalBillingCosts;
    }
}
