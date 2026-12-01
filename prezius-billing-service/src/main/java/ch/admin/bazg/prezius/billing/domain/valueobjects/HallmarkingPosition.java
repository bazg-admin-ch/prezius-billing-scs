package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import com.google.common.primitives.Booleans;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder(toBuilder = true)
public record HallmarkingPosition(
        UUID id,
        int number,
        String responsibilityMark,
        int batchCount,
        int pieceCount,
        GoodsType goodsType,
        boolean ag,
        boolean au,
        boolean pd,
        boolean pt,
        BigDecimal deliveryCost,
        Category category,
        String fineness,
        String clientReference
        ) {

         public long getMetalCount() {
                 return Booleans.asList(au(), ag(), pd(), pt())
                                .stream()
                                .filter(Boolean.TRUE::equals)
                                .count();
        }

}