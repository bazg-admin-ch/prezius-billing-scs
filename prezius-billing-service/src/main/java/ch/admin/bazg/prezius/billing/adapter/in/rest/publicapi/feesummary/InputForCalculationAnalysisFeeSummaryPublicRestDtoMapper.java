package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisFeeSummaryRequestDto;
import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisPositionInput;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring", nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
interface InputForCalculationAnalysisFeeSummaryPublicRestDtoMapper {

    default GetAnalysisFeeSummaryQuery.Input toInput(final AnalysisFeeSummaryRequestDto dto) {
        return new GetAnalysisFeeSummaryQuery.Input(toAnalysisOrder(dto), toAnalysisFeeHoursByPositionMap(dto.getPositionsInput()));
    }

    @Mapping(source = "orderId", target = "id")
    @Mapping(source = "positionsInput", target = "positions")
    AnalysisOrder toAnalysisOrder(AnalysisFeeSummaryRequestDto dto);

    default Map<UUID, BigDecimal> toAnalysisFeeHoursByPositionMap(final List<AnalysisPositionInput> positionsInput) {
        return positionsInput.stream()
                .filter(position -> position.getId() != null && position.getAnalysisFeeHours() != null)
                .collect(Collectors.toMap(
                        AnalysisPositionInput::getId,
                        AnalysisPositionInput::getAnalysisFeeHours
                ));
    }

}
