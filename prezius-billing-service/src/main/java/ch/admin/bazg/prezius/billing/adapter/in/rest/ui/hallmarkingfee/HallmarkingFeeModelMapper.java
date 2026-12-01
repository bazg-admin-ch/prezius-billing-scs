package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingfee;

import ch.admin.bazg.prezius.billing.api.ui.model.HallmarkingFeeUpdateRequestDto;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
interface HallmarkingFeeModelMapper {

    @Mapping(source = "transferFixedPrice", target = "transferFeePackageActivated")
    HallmarkingFee toModel(HallmarkingFeeUpdateRequestDto hallmarkingFeeUpdateRequestDto);
}
