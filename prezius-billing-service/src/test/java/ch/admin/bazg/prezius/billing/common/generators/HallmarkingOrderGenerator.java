package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingLocation;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Component
public class HallmarkingOrderGenerator {

    private final HallmarkingPositionGenerator positionGenerator = new HallmarkingPositionGenerator();

    public HallmarkingOrder generate() {
        return this.generate(null);
    }

    public HallmarkingOrder generate(final Function<HallmarkingOrder.HallmarkingOrderBuilder, HallmarkingOrder.HallmarkingOrderBuilder> decorator) {
        final var order = new HallmarkingOrder(
                UUID.randomUUID(), UUID.randomUUID().toString(),
                ControlOffice.BASC, "48534", null,
                false, HallmarkingLocation.OFFICE,
                Invoicing.SINGLE_BILL,
                List.of(positionGenerator.generate())
                );
        if (decorator != null) {
            return decorator.apply(order.toBuilder()).build();
        }
        return order;
    }
}
