package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.order;

import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.common.dto.HallmarkingOrderPublicRestDto;
import ch.admin.bazg.prezius.common.dto.HallmarkingPositionPublicRestDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
interface PublicHallmarkingOrderResponseDtoMapper {

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "controlOffice", source = "office")
    HallmarkingOrder toModel(HallmarkingOrderPublicRestDto orderPublicRestDto);

    List<HallmarkingPosition> toPositionModelList(List<HallmarkingPositionPublicRestDto> positionPublicRestDtoList);

    HallmarkingPosition toPositionModel(HallmarkingPositionPublicRestDto positionPublicRestDto);
}
