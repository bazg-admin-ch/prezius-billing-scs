package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.offices;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface ControlOfficeMapper {
    
    ch.admin.bazg.prezius.common.domain.order.ControlOffice toDomain(ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice controlOffice);
    
    ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice toDto(ch.admin.bazg.prezius.common.domain.order.ControlOffice controlOffice);
}
