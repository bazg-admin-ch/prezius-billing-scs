package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import java.util.List;
import java.util.UUID;

public interface PublishCreateSalesOrderEventUseCase {
    void process(List<UUID> invoiceBusinessId);
}
