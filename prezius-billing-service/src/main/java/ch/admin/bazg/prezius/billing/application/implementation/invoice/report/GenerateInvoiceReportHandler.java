package ch.admin.bazg.prezius.billing.application.implementation.invoice.report;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase;
import ch.admin.bazg.prezius.billing.application.service.search.InvoiceSearchService;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.InvoiceDetails;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;
import ch.admin.bazg.quadrel.filter.QdFilter;
import ch.admin.bazg.quadrel.filter.QdFilterCategory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@Component
@Transactional
@RequiredArgsConstructor
class GenerateInvoiceReportHandler implements GenerateInvoiceReportUseCase {

    private final InvoiceSearchService invoiceSearchService;
    private final ExecutableBusinessPartnerService executableBusinessPartnerService;

    private static final long SEQUENCE_NUMBER_START = 20240000L;

    @Override
    public Flux<InvoiceLineItemOutput> generate(final QdFilter filter, final AuthorizationInfo authorizationInfo) {
        final List<InvoiceDetails> invoiceDetails = invoiceSearchService.searchByAuthInfoFilterAndBusinessId(authorizationInfo, filter, "");

        final DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH);
        final LocalDate filterEndDate;
        try {
            filterEndDate = filter.categories().stream()
                    .filter(category -> category.category().contains("creationDate"))
                    .findFirst()
                    .map(QdFilterCategory::items)
                    .map(List::getLast)
                    .map(endDate -> LocalDateTime.parse(endDate, inputFormatter).toLocalDate().plusDays(1))
                    .orElseThrow();
        } catch (final Exception e) {
            throw new PreziusValidationException("EndDate is invalid", e);
        }


        final var resultList = invoiceDetails.stream()
                             .map(id -> this.mapToLineItem(filterEndDate, id))
                             .flatMap(List::stream)
                             .toList();
        return Flux.fromIterable(resultList);
    }

    private List<InvoiceLineItemOutput> mapToLineItem(final LocalDate filterEndDate, final InvoiceDetails invoiceDetails) {
        final var invoice = invoiceDetails.invoice();
        final var executableBusinessPartnerInfo = executableBusinessPartnerService.createExecutableBusinessPartnerInfo(
                invoiceDetails.invoiceRecipient(), invoiceDetails.intermediaryBusinessPartner());
        final var invoiceNumber = calculateInvoiceNumber(invoiceDetails.invoice());
        final var totalInvoiceCostsNoVat = invoiceDetails.invoice().getTotalCostsNoVat();

        if (invoice.getBillableKind() == BillableKind.MANUAL) {
            return mapManualToLineItems(filterEndDate, invoice, executableBusinessPartnerInfo, invoiceNumber, totalInvoiceCostsNoVat);
        }

        final var hallmarkingLineItem = new InvoiceLineItemOutput(
                invoiceNumber, filterEndDate, invoice.getBusinessId(),
                totalInvoiceCostsNoVat, executableBusinessPartnerInfo,
                LineArticle.HALLMARKING, invoice.getTotalTypeSpecificCostsByType(Billing.BillingType.HALLMARKING_ORDER));
        final var packingLineItem = new InvoiceLineItemOutput(
                invoiceNumber, filterEndDate, invoice.getBusinessId(),
                totalInvoiceCostsNoVat, executableBusinessPartnerInfo,
                LineArticle.PACKING, invoice.getTotalPackingCosts());
        final var shippingLineItem = new InvoiceLineItemOutput(
                invoiceNumber, filterEndDate, invoice.getBusinessId(),
                totalInvoiceCostsNoVat, executableBusinessPartnerInfo,
                LineArticle.SHIPPING, invoice.getTotalShippingCosts());
        final var analysisLineItem = new InvoiceLineItemOutput(
                invoiceNumber, filterEndDate, invoice.getBusinessId(),
                totalInvoiceCostsNoVat, executableBusinessPartnerInfo,
                LineArticle.ANALYSIS, invoice.getTotalTypeSpecificCostsByType(Billing.BillingType.ANALYSIS_ORDER));
        return Stream.of(hallmarkingLineItem, packingLineItem, shippingLineItem, analysisLineItem)
                     .filter(lineItem -> lineItem.getLineItemCosts().compareTo(BigDecimal.ZERO) > 0)
                     .toList()
                ;
    }

    private List<InvoiceLineItemOutput> mapManualToLineItems(
            final LocalDate filterEndDate,
            final Invoice invoice,
            final GenerateInvoiceReportUseCase.BusinessPartnerInfo executableBusinessPartnerInfo,
            final long invoiceNumber,
            final BigDecimal totalInvoiceCostsNoVat) {
        if (invoice.getTenant() != Tenant.NE) {
            return List.of();
        }
        final List<ManualBillingPosition> hallmarkingPositions = invoice.getManualBillingPositionsByFeeRubric(FeeRubric.HALLMARKING);
        if (hallmarkingPositions.isEmpty()) {
            return List.of();
        }
        final BigDecimal hallmarkingCosts = hallmarkingPositions.stream()
                .map(ManualBillingPosition::getCostNoVat)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return List.of(new InvoiceLineItemOutput(
                invoiceNumber, filterEndDate, invoice.getBusinessId(),
                totalInvoiceCostsNoVat, executableBusinessPartnerInfo,
                LineArticle.HALLMARKING, hallmarkingCosts));
    }

    private long calculateInvoiceNumber(final Invoice invoice) {
        return Long.sum(SEQUENCE_NUMBER_START, invoice.getSequenceNumber());
    }

}
