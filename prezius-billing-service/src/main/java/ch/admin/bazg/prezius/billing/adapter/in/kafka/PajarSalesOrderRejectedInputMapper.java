package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.Item;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderRejectedPayload;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.ProcessRejectedSalesOrderUseCase;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
interface PajarSalesOrderRejectedInputMapper {

    @Named("toItems")
    static List<ProcessRejectedSalesOrderUseCase.Input.Item> toItems(final List<Item> items) {
        return items.stream()
                    .map(i -> new ProcessRejectedSalesOrderUseCase.Input.Item(i.getId().toString(), i.getMessage()))
                    .toList();
    }

    @Named("toUUID")
    static UUID toUUID(String id) {
        return UUID.fromString(id);
    }

    @Mapping(source = "salesOrderRequestId", target = "salesOrderRequestId", qualifiedByName = "toUUID")
    @Mapping(source = "items", target = "items", qualifiedByName = "toItems")
    ProcessRejectedSalesOrderUseCase.Input toInput(PajarSalesOrderRejectedPayload payload);
}
