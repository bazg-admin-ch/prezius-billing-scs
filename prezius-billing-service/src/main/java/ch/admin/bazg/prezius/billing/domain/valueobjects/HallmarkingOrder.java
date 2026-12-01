package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.billing.domain.valueobjects.order.Order;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingLocation;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

@Builder(toBuilder = true)
public record HallmarkingOrder (
        UUID orderId,
        String orderBusinessId,
        ControlOffice controlOffice,
        String businessPartnerId,
        String intermediaryBusinessPartnerId,
        boolean certifiedMaterial,
        HallmarkingLocation hallmarkingLocation,
        Invoicing invoicing,
        List<HallmarkingPosition> positions
) implements Order {

    public int getTotalPieceCount() {
        return this.positions().stream()
                .mapToInt(HallmarkingPosition::pieceCount)
                .sum();
    }

    @Override
    public OrderType orderType() {
        return OrderType.HALLMARKING;
    }
}
