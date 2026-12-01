package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingFeeSummaryResponseDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface HallmarkingFeeSummaryPublicRestDtoMapper {

    HallmarkingFeeSummaryResponseDto toFeeSummaryDto(GetHallmarkingFeeSummaryQuery.Output output);

}
