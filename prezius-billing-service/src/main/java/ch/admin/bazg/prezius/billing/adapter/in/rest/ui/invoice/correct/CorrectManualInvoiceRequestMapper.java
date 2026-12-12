package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.correct;

import ch.admin.bazg.prezius.billing.api.ui.model.CorrectManualInvoiceRequestDto;
import ch.admin.bazg.prezius.billing.api.ui.model.NewManualInvoicePositionDto;
import ch.admin.bazg.prezius.billing.api.ui.model.UpdatedManualInvoicePositionDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CorrectManualInvoiceUseCase;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import java.util.UUID;

@Mapper(componentModel = "spring", nullValueIterableMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
interface CorrectManualInvoiceRequestMapper {

    @Mapping(source = "invoiceId", target = "invoiceId")
    @Mapping(source = "requestDto.invoiceVersion", target = "invoiceVersion")
    @Mapping(source = "requestDto.updatedPositions", target = "updatedPositions")
    @Mapping(source = "requestDto.newPositions", target = "newPositions")
    @Mapping(source = "authorizationInfo", target = "authorizationInfo")
    @Mapping(source = "isBazgEmployee", target = "isBazgEmployee")
    CorrectManualInvoiceUseCase.Input toUseCaseInput(
            UUID invoiceId,
            CorrectManualInvoiceRequestDto requestDto,
            AuthorizationInfo authorizationInfo,
            boolean isBazgEmployee);

    CorrectManualInvoiceUseCase.Input.UpdatedPositionInput toUpdatedPositionInput(UpdatedManualInvoicePositionDto dto);

    CorrectManualInvoiceUseCase.Input.NewPositionInput toNewPositionInput(NewManualInvoicePositionDto dto);

    FeeRubric toDomainFeeRubric(ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric feeRubric);
}
