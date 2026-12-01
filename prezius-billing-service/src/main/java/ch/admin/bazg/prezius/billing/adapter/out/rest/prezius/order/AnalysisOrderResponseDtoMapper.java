package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.order;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.common.dto.AnalysisOrderPublicRestDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
interface AnalysisOrderResponseDtoMapper {

    List<AnalysisOrder> toAnalysisOrderList(List<AnalysisOrderPublicRestDto> analysisOrderPublicRestDtoList);

    @Mapping(source = "office", target = "controlOffice")
    AnalysisOrder toAnalysisOrder(AnalysisOrderPublicRestDto analysisOrderPublicRestDto);
}
