package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.search;

import ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice;
import ch.admin.bazg.prezius.billing.api.ui.model.InvoiceItemDto;
import ch.admin.bazg.prezius.billing.api.ui.model.SearchInvoiceResponseItemDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SearchInvoicesUseCase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
interface SearchInvoicesResponseMapper {

    List<SearchInvoiceResponseItemDto> toResponseDtoList(final List<SearchInvoicesUseCase.OutputItem> invoiceOutputItems);

    @Mapping(source = "invoiceDetails.invoice.id", target = "id")
    @Mapping(source = "invoiceDetails.invoice.invoiceItems", target = "items")
    @Mapping(source = "invoiceDetails.invoiceRecipient.id", target = "businessPartnerId")
    @Mapping(source = "invoiceDetails.invoiceRecipient.name", target = "businessPartner")
    @Mapping(source = "invoiceDetails.intermediaryBusinessPartner.id", target = "intermediaryBusinessPartnerId")
    @Mapping(source = "invoiceDetails.intermediaryBusinessPartner.name", target = "intermediaryBusinessPartner")
    @Mapping(source = "invoiceDetails.invoice.businessId", target = "businessId")
    @Mapping(source = "invoiceDetails.invoice.office", target = "office")
    @Mapping(source = "invoiceDetails.invoice.creationDate", target = "creationDate")
    @Mapping(source = "invoiceDetails.invoice.totalCostsWithVat", target = "totalCostsWithVat")
    @Mapping(source = "invoiceDetails.invoice.billableKind", target = "billableKind")
    @Mapping(source = "invoiceDetails.invoice.status", target = "status")
    @Mapping(source = "invoiceDetails.invoice.correction.status", target = "correctionStatus")
    @Mapping(source = "invoiceDetails.invoice.version", target = "invoiceVersion")
    SearchInvoiceResponseItemDto toResponseDto(final SearchInvoicesUseCase.OutputItem invoiceOutputItem);

    @Mapping(source = "billing.billingType", target = "billingType")
    InvoiceItemDto toInvoiceItemDto(final InvoiceItem invoiceItem);

    SearchInvoiceResponseItemDto.BillableKindEnum mapBillableKind(BillableKind billableKind);

    ControlOffice mapOffice(ch.admin.bazg.prezius.common.domain.order.ControlOffice office);

    InvoiceItemDto.BillingTypeEnum mapBillingType(Billing.BillingType billingType);

    SearchInvoiceResponseItemDto.CorrectionStatusEnum mapCorrectionStatus(InvoiceCorrectionStatus status);

    SearchInvoiceResponseItemDto.StatusEnum mapStatus(InvoiceStatus status);
}
