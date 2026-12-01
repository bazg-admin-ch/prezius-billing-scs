package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.invoices;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetInvoiceByIdQuery;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface InvoicePublicRestDtoMapper {

    InvoicePublicRestDto toDto(GetInvoiceByIdQuery.Output output);

}
