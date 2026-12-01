package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPosition;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Function;

public class AnalysisPositionGenerator {
    public AnalysisPosition generate() {
        return this.generate(null);
    }

    public AnalysisPosition generate(final Function<AnalysisPosition.AnalysisPositionBuilder, AnalysisPosition.AnalysisPositionBuilder> decorator) {
        final var position = new AnalysisPosition(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID().toString(),
                1, "desc", BigDecimal.ZERO
        );
        if (decorator != null) {
            return decorator.apply(position.toBuilder()).build();
        }
        return position;
    }
}
