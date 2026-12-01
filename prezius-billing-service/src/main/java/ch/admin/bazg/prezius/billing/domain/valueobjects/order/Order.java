package ch.admin.bazg.prezius.billing.domain.valueobjects.order;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.OrderType;

import java.util.UUID;

public interface Order {

    UUID orderId();
    String orderBusinessId();
    ControlOffice controlOffice();
    String businessPartnerId();
    String intermediaryBusinessPartnerId();
    Invoicing invoicing();
    OrderType orderType();
}
