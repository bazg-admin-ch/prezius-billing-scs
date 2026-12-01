package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.order.OrderType;

import java.util.UUID;

public interface CreateInvoiceItemForOrderUseCase {

    void process(OrderType orderType, UUID orderId);
}
