package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.function.Function;

@Component
public class FeeGenerator {

    public HallmarkingFee generateForHallmarking() {
        return this.generateForHallmarking(null);
    }

    public HallmarkingFee generateForHallmarking(final Function<HallmarkingFee.HallmarkingFeeBuilder, HallmarkingFee.HallmarkingFeeBuilder> decorator) {
        final var order = HallmarkingFee.createNew(UUID.randomUUID().toString(), UUID.randomUUID(), ControlOffice.BIEC);
        if (decorator != null) {
            return decorator.apply(order.toBuilder()).build();
        }
        return order;
    }

    public AnalysisFee generateForAnalysis() {
        return this.generateForAnalysis(null);
    }

    public AnalysisFee generateForAnalysis(final Function<AnalysisFee.AnalysisFeeBuilder, AnalysisFee.AnalysisFeeBuilder> decorator) {
        final var order = AnalysisFee.createNew(UUID.randomUUID().toString(), UUID.randomUUID(), ControlOffice.BASC);
        if (decorator != null) {
            return decorator.apply(order.toBuilder()).build();
        }
        return order;
    }
}
