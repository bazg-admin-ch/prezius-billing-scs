package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.manual;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface ManualInvoiceControlOfficeMapper {

    ControlOffice toDomain(ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice controlOffice);
}
