package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Function;

@Component
public class HallmarkingPositionGenerator {

    public HallmarkingPosition generate() {
        return this.generate(null);
    }

    public HallmarkingPosition generate(final Function<HallmarkingPosition.HallmarkingPositionBuilder, HallmarkingPosition.HallmarkingPositionBuilder> decorator) {
        final var position = new HallmarkingPosition(
                UUID.randomUUID(), 1,
                "363",
                2, 20,
                GoodsType.JEWELRY,
                false, false, false, false,
                BigDecimal.TWO,
                Category.NORMAL, "fine", "clientReference"
                );
        if (decorator != null) {
            return decorator.apply(position.toBuilder()).build();
        }
        return position;
    }
}
