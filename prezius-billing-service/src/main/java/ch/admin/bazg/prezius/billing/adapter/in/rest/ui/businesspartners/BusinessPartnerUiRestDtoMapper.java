package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.businesspartners;

import ch.admin.bazg.prezius.billing.api.ui.model.BusinessPartnerUiRestDto;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
interface BusinessPartnerUiRestDtoMapper {

    List<BusinessPartnerUiRestDto> toDtoList(List<BusinessPartner> businessPartners);

    BusinessPartnerUiRestDto toDto(BusinessPartner businessPartner);

}
