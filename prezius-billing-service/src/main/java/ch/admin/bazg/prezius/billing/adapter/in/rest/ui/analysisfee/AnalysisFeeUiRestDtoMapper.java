package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisfee;

import ch.admin.bazg.prezius.billing.api.ui.model.UpdateAnalysisFeeResponseBodyUiRestDto;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface AnalysisFeeUiRestDtoMapper {

    UpdateAnalysisFeeResponseBodyUiRestDto toResponseBodyDto(AnalysisFee analysisFee);
}
