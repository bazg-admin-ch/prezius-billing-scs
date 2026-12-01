package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.validation;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Complaint;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.Map;
import java.util.UUID;

@Mapper(componentModel = "spring")
interface ComplaintDtoToModelMapper {

    Map<UUID, Complaint> toModelMap(final Map<UUID, ComplaintDto> complaintMap);

    @Mapping(target = "contestedBatchCount", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_DEFAULT)
    @Mapping(target = "contestedPieceCount", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_DEFAULT)
    Complaint toModel(final ComplaintDto complaintDto);

}
