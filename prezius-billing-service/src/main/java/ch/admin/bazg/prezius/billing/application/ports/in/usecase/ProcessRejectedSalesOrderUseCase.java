package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import java.util.List;
import java.util.UUID;

public interface ProcessRejectedSalesOrderUseCase {

    void process(Input input);

    record Input(UUID salesOrderRequestId, List<Item> items){
        public record Item(String id, String message){}
    }

}
