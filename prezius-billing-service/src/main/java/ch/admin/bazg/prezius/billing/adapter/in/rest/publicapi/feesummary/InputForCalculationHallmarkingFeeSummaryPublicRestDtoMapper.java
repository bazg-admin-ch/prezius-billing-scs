package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingFeeSummaryRequestDto;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingInput;
import ch.admin.bazg.prezius.billing.publicapi.model.OrderInput;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mapper(componentModel = "spring", nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
interface InputForCalculationHallmarkingFeeSummaryPublicRestDtoMapper {

    GetHallmarkingFeeSummaryQuery.Input toInput(HallmarkingFeeSummaryRequestDto dto);

    @Mapping(source = "positionsInput", target = "positions")
    HallmarkingOrder toHallmarkingOrder(OrderInput dto);

    Map<UUID, List<Hallmarking>> toHallmarkingByPositionIdInputMap(
            Map<String, List<HallmarkingInput>> hallmarkingsPerPositionInput);

    List<Hallmarking> toHallmarkingInputList(List<HallmarkingInput> dto);

}
