package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Function;

@Component
public class AnalysisPositionFeeGenerator {

    private final FeeGenerator feeGenerator = new FeeGenerator();

    public AnalysisPositionFee generate() {
        return this.generate(null);
    }

    public AnalysisPositionFee generate(final Function<AnalysisPositionFee.AnalysisPositionFeeBuilder, AnalysisPositionFee.AnalysisPositionFeeBuilder> decorator) {
        final var order = AnalysisPositionFee.createNew(BigDecimal.valueOf(100.00), UUID.randomUUID(), feeGenerator.generateForAnalysis());
        if (decorator != null) {
            return decorator.apply(order.toBuilder()).build();
        }
        return order;
    }
}
