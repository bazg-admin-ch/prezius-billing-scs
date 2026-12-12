package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.positions;

import ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric;
import ch.admin.bazg.prezius.billing.api.ui.model.ManualInvoicePositionDto;
import ch.admin.bazg.prezius.billing.api.ui.model.ManualInvoicePositionsResponseDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetManualInvoicePositionsQuery;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface GetManualInvoicePositionsResponseMapper {

    ManualInvoicePositionsResponseDto toResponseDto(GetManualInvoicePositionsQuery.Output output);

    ManualInvoicePositionDto toPositionDto(GetManualInvoicePositionsQuery.Output.Position position);

    FeeRubric toApiFeeRubric(ch.admin.bazg.prezius.billing.domain.FeeRubric feeRubric);
}
