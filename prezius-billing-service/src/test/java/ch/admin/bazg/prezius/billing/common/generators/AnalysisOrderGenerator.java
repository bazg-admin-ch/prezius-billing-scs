package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Component
public class AnalysisOrderGenerator {

    private final AnalysisPositionGenerator positionGenerator = new AnalysisPositionGenerator();

    public AnalysisOrder generate() {
        return this.generate(null);
    }

    public AnalysisOrder generate(final Function<AnalysisOrder.AnalysisOrderBuilder, AnalysisOrder.AnalysisOrderBuilder> decorator) {
        final var order = new AnalysisOrder(
                UUID.randomUUID(), UUID.randomUUID().toString(),
                ControlOffice.BASC, "48534", null,
                Invoicing.SINGLE_BILL,
                List.of(positionGenerator.generate()),
                AnalysisType.CONFORMITY_EVALUATION, null,
                false,
                false, false, false, false,
                "clientRef"
        );
        if (decorator != null) {
            return decorator.apply(order.toBuilder()).build();
        }
        return order;
    }
}
