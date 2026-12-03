package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.search;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SearchInvoicesUseCase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {SearchInvoicesResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class SearchInvoicesResponseMapperTest {

    private final SearchInvoicesResponseMapper searchInvoicesResponseMapper;
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void toResponseDto_whenInvoiceHasCorrection_thenMapVersionAndCorrectionStatus() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId("260330-PMIC-00-666666")
                        .status(InvoiceCorrectionStatus.SALES_ORDER_CREATED)
                        .build())
                .invoiceItems(List.of(InvoiceItemGenerator.generateForHallmarking())));
        final var businessPartner = businessPartnerGenerator.generate();
        final var invoiceDetails = SearchInvoicesUseCase.OutputItem.of(invoice, businessPartner, null, "link");

        final var responseDto = searchInvoicesResponseMapper.toResponseDtoList(List.of(invoiceDetails)).getFirst();

        assertThat(responseDto.getCorrectionStatus().getValue()).isEqualTo("SALES_ORDER_CREATED");
        assertThat(responseDto.getInvoiceVersion()).isEqualTo(invoice.getVersion());
    }

    @Test
    void toResponseDto_whenCalled_thenReturnMapped() {
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking();
        final var businessPartner = businessPartnerGenerator.generate();
        final var intermediaryBusinessPartner = businessPartnerGenerator.generate(bp -> bp.id("454").name("ibp"));
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId(businessPartner.getId())
                .intermediaryBusinessPartnerId(intermediaryBusinessPartner.getId())
                .invoiceItems(List.of(invoiceItem)));
        final var invoiceDocumentLink = "myLinK";
        final var invoiceDetails = SearchInvoicesUseCase.OutputItem.of(invoice, businessPartner, intermediaryBusinessPartner, invoiceDocumentLink);

        final var responseDtoList = searchInvoicesResponseMapper.toResponseDtoList(List.of(invoiceDetails));

        final var firstInvoiceDto = responseDtoList.getFirst();
        assertThat(firstInvoiceDto.getId()).isEqualTo(invoice.getId());
        assertThat(firstInvoiceDto.getBusinessId()).isEqualTo(invoice.getBusinessId());
        assertThat(firstInvoiceDto.getBusinessPartner()).isEqualTo(businessPartner.getName());
        assertThat(firstInvoiceDto.getBusinessPartnerId()).isEqualTo(invoice.getBusinessPartnerId());
        assertThat(firstInvoiceDto.getIntermediaryBusinessPartner()).isEqualTo(intermediaryBusinessPartner.getName());
        assertThat(firstInvoiceDto.getIntermediaryBusinessPartnerId()).isEqualTo(invoice.getIntermediaryBusinessPartnerId());
        assertThat(firstInvoiceDto.getOffice().getValue()).isEqualTo(invoice.getOffice().name());
        assertThat(firstInvoiceDto.getCreationDate()).isEqualTo(invoice.getCreationDate().toLocalDate());
        assertThat(firstInvoiceDto.getTotalCostsWithVat()).isEqualTo(invoice.getTotalCostsWithVat());
        assertThat(firstInvoiceDto.getBillableKind().getValue()).isEqualTo(invoice.getBillableKind().name());
        assertThat(firstInvoiceDto.getStatus().getValue()).isEqualTo(invoice.getStatus().name());
        assertThat(firstInvoiceDto.getInvoiceDocumentDeeplink()).isEqualTo(invoiceDocumentLink);
        assertThat(firstInvoiceDto.getItems()).hasSize(1);
        assertThat(firstInvoiceDto.getItems().getFirst().getId()).isEqualTo(invoiceItem.getId());
        assertThat(firstInvoiceDto.getItems().getFirst().getBillableBusinessId()).isEqualTo(invoiceItem.getBillableBusinessId());
        assertThat(firstInvoiceDto.getItems().getFirst().getBillableId()).isEqualTo(invoiceItem.getBillableId());
        assertThat(firstInvoiceDto.getItems().getFirst().getBillingType().getValue()).isEqualTo(invoiceItem.getBilling().getBillingType().name());
        assertThat(firstInvoiceDto.getItems().getFirst().getTotalCostsWithVat()).isEqualByComparingTo(invoiceItem.getTotalCostsWithVat());
    }

    @ParameterizedTest
    @EnumSource(BillableKind.class)
    void mapBillableKind_whenCalledWithAllValues_thenMapsCorrectly(final BillableKind billableKind) {
        final var result = searchInvoicesResponseMapper.mapBillableKind(billableKind);
        
        assertThat(result).isNotNull();
        assertThat(result.getValue()).isEqualTo(billableKind.name());
    }

    @Test
    void mapBillableKind_whenNull_thenReturnsNull() {
        final var result = searchInvoicesResponseMapper.mapBillableKind(null);
        
        assertThat(result).isNull();
    }

    @ParameterizedTest
    @EnumSource(ControlOffice.class)
    void mapOffice_whenCalledWithAllValues_thenMapsCorrectly(final ControlOffice office) {
        final var result = searchInvoicesResponseMapper.mapOffice(office);
        
        assertThat(result).isNotNull();
        assertThat(result.getValue()).isEqualTo(office.name());
    }

    @Test
    void mapOffice_whenNull_thenReturnsNull() {
        final var result = searchInvoicesResponseMapper.mapOffice(null);
        
        assertThat(result).isNull();
    }

    @ParameterizedTest
    @EnumSource(Billing.BillingType.class)
    void mapBillingType_whenCalledWithAllValues_thenMapsCorrectly(final Billing.BillingType billingType) {
        final var result = searchInvoicesResponseMapper.mapBillingType(billingType);
        
        assertThat(result).isNotNull();
        assertThat(result.getValue()).isEqualTo(billingType.name());
    }

    @Test
    void mapBillingType_whenNull_thenReturnsNull() {
        final var result = searchInvoicesResponseMapper.mapBillingType(null);
        
        assertThat(result).isNull();
    }

    @ParameterizedTest
    @EnumSource(InvoiceStatus.class)
    void mapStatus_whenCalledWithAllValues_thenMapsCorrectly(final InvoiceStatus status) {
        final var result = searchInvoicesResponseMapper.mapStatus(status);

        assertThat(result).isNotNull();
        assertThat(result.getValue()).isEqualTo(status.name());
    }

    @Test
    void mapStatus_whenNull_thenReturnsNull() {
        final var result = searchInvoicesResponseMapper.mapStatus(null);

        assertThat(result).isNull();
    }

}