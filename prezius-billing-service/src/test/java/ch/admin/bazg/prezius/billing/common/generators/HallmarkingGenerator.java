package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.function.Function;

@Component
public class HallmarkingGenerator {

    public Hallmarking generate() {
        return this.generate(null);
    }

    public Hallmarking generate(final Function<Hallmarking.HallmarkingBuilder, Hallmarking.HallmarkingBuilder> decorator) {
        final var hallmarking = new Hallmarking(
                UUID.randomUUID(), UUID.randomUUID(),
                HallmarkingType.SINGLE_SWISS,
                HallmarkingMethod.MECHANICAL,
                "hallmarkingToolReference");
        if (decorator != null) {
            return decorator.apply(hallmarking.toBuilder()).build();
        }
        return hallmarking;
    }
}
