package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisFeeSummaryResponseDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface AnalysisFeeSummaryPublicRestDtoMapper {

    AnalysisFeeSummaryResponseDto toFeeSummaryDto(GetAnalysisFeeSummaryQuery.Output output);

}
