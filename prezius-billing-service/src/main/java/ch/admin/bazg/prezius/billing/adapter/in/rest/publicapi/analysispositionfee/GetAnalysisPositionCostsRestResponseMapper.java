package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysispositionfee;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisPositionCostsQuery;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface GetAnalysisPositionCostsRestResponseMapper {

    GetAnalysisPositionCostsResponseDto toResponseDto(GetAnalysisPositionCostsQuery.Output output);

}
