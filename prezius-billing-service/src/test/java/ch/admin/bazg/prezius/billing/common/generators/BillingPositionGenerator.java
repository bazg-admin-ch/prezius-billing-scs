package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Function;

@Component
public class BillingPositionGenerator {

    public HallmarkingBillingPosition generateForHallmarking() {
        return this.generateForHallmarking(null);
    }

    public HallmarkingBillingPosition generateForHallmarking(final Function<HallmarkingBillingPosition.HallmarkingBillingPositionBuilder, HallmarkingBillingPosition.HallmarkingBillingPositionBuilder> decorator) {
        final var billingPosition = new HallmarkingBillingPosition(
                null, 1,
                GoodsType.JEWELRY, Category.NORMAL,
                true, true, false, false,
                "fineness", 2, 15,
                "clientReference", AggregatedHallmarkingMethod.MECHANICAL,
                HallmarkingType.DOUBLE,
                BigDecimal.valueOf(3.0), BigDecimal.valueOf(6.0),
                null
        );
        if (decorator != null) {
            return decorator.apply(billingPosition.toBuilder()).build();
        }
        return billingPosition;
    }

    public AnalysisBillingPosition generateForAnalysis() {
        return this.generateForAnalysis(null);
    }

    public AnalysisBillingPosition generateForAnalysis(final Function<AnalysisBillingPosition.AnalysisBillingPositionBuilder, AnalysisBillingPosition.AnalysisBillingPositionBuilder> decorator) {
        final var billingPosition = AnalysisBillingPosition.createNew(
                UUID.randomUUID(), 1, "desc", BigDecimal.valueOf(6.0)
        );
        if (decorator != null) {
            return decorator.apply(billingPosition.toBuilder()).build();
        }
        return billingPosition;
    }

    public ManualBillingPosition generateForManual() {
        return ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_WITH_VAT, BigDecimal.valueOf(6.0));
    }
}
