package ch.admin.bazg.prezius.billing.application.service.search;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.valueobjects.InvoiceDetails;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import ch.admin.bazg.quadrel.filter.QdFilter;
import ch.admin.bazg.quadrel.filter.QdFilterCategory;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class InvoiceSearchServiceIT extends ITBase {

    private final InvoiceSearchService serviceUnderTest;

    private BusinessPartner storedBusinessPartner;

    private static final AuthorizationInfo CAN_ACCESS_ALL = AuthorizationInfo.createCanAccessAll();
    private static final QdFilter EMPTY_FILTER = new QdFilter(List.of());

    @BeforeEach
    void setup() {
        this.storedBusinessPartner = this.storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("256532")));
    }

    @Test
    void whenNoFilterIsSet_thenReturnAllInvoicesWithIntermediaryBp() {
        final BusinessPartner businessPartner = storageHelper.store(businessPartnerGenerator.generate());
        final BusinessPartner intermediaryBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(ibp -> ibp.id("6543")));
        final Invoice invoice1 = storageHelper.store(InvoiceGenerator.generate(i -> i
                                                                                       .businessPartnerId(businessPartner.getId())
                                                                                       .intermediaryBusinessPartnerId(intermediaryBusinessPartner.getId())
                                                                              ));
        final Invoice invoice2 = storageHelper.store(InvoiceGenerator.generate(i -> i.businessPartnerId(businessPartner.getId())));
        final Invoice invoice3 = storageHelper.store(InvoiceGenerator.generate(i -> i.businessPartnerId(businessPartner.getId())));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, EMPTY_FILTER, "");

        assertThat(result)
                .hasSize(3)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoice1.getId(), invoice2.getId(), invoice3.getId());
        assertThat(result.getFirst().invoiceRecipient().getId()).isEqualTo(businessPartner.getId());
        assertThat(result.getFirst().intermediaryBusinessPartner().getId()).isEqualTo(intermediaryBusinessPartner.getId());
        assertThat(result.getFirst().invoice().getTotalCostsWithVat()).isNotNull();
        assertThat(result.get(1).invoiceRecipient().getId()).isEqualTo(businessPartner.getId());
        assertThat(result.get(1).intermediaryBusinessPartner()).isNull();
        assertThat(result.get(2).invoiceRecipient().getId()).isEqualTo(businessPartner.getId());
        assertThat(result.get(2).intermediaryBusinessPartner()).isNull();
    }

    @Test
    void whenAuthInfoContainsBpId_thenReturnInvoiceWithRightBp() {
        final String businessPartnerIdToSearch = storedBusinessPartner.getId();
        final Invoice invoiceToFind = storageHelper.store(InvoiceGenerator.generate(i -> i.businessPartnerId(businessPartnerIdToSearch)));
        storageHelper.store(InvoiceGenerator.generate(i -> i.businessPartnerId("otherBp")));
        final var authInfoOnlyBusinessPartner = new AuthorizationInfo(false, List.of(businessPartnerIdToSearch), List.of());

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(authInfoOnlyBusinessPartner, EMPTY_FILTER, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceToFind.getId());
    }

    @Test
    void whenAuthInfoContainsTenantBazg_thenReturnInvoiceWithTenantBazg() {
        final Invoice invoiceOfficeBazg = storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(ControlOffice.BASC)
                .businessPartnerId(storedBusinessPartner.getId())));
        storageHelper.store(InvoiceGenerator.generate(i -> i.office(ControlOffice.CDFC)));
        final var authInfoOnlyBazg = new AuthorizationInfo(false, List.of(), List.of(Tenant.BAZG));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(authInfoOnlyBazg, EMPTY_FILTER, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceOfficeBazg.getId());
    }

    @Test
    void whenAuthInfoContainsTenantNe_thenReturnInvoiceWithTenantNe() {
        final Invoice invoiceOfficeNe = storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(ControlOffice.CDFC)
                .businessPartnerId(storedBusinessPartner.getId())));
        storageHelper.store(InvoiceGenerator.generate(i -> i.office(ControlOffice.GDPC)));
        final var authInfoOnlyNe = new AuthorizationInfo(false, List.of(), List.of(Tenant.NE));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(authInfoOnlyNe, EMPTY_FILTER, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceOfficeNe.getId());
    }

    @Test
    void whenAuthInfoContainsTenant_thenReturnManualInvoicesOfThatTenantOnly() {
        final Invoice manualInvoiceBazg = storageHelper.store(InvoiceGenerator.generate(i -> i
                .billableKind(BillableKind.MANUAL)
                .office(ControlOffice.BIEC)
                .businessPartnerId(storedBusinessPartner.getId())));
        final Invoice manualInvoiceNe = storageHelper.store(InvoiceGenerator.generate(i -> i
                .billableKind(BillableKind.MANUAL)
                .office(ControlOffice.CDFC)
                .businessPartnerId(storedBusinessPartner.getId())));
        final var authInfoOnlyBazg = new AuthorizationInfo(false, List.of(), List.of(Tenant.BAZG));
        final var authInfoOnlyNe = new AuthorizationInfo(false, List.of(), List.of(Tenant.NE));

        final var resultBazg = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(authInfoOnlyBazg, EMPTY_FILTER, "");
        final var resultNe = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(authInfoOnlyNe, EMPTY_FILTER, "");

        assertThat(resultBazg)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .containsExactly(manualInvoiceBazg.getId());
        assertThat(resultNe)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .containsExactly(manualInvoiceNe.getId());
    }

    @Test
    void whenFilterWithCreationDateStartAndEnd_thenReturnInvoicesWithCreationDateInThisPeriod() {
        final LocalDateTime searchStartDate = LocalDateTime.of(2024, 4, 10, 0, 0);
        final LocalDateTime searchEndDate = LocalDateTime.of(2024, 4, 15, 0, 0);
        final Invoice invoiceCreatedAtStartDate = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .creationDate(searchStartDate)));
        final Invoice invoiceCreatedAtEndDate = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .creationDate(searchEndDate)));
        final Invoice invoiceCreatedInBetween = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .creationDate(searchStartDate.plusDays(2))));
        final Invoice invoiceCreatedBeforeStartDate = storageHelper.store(InvoiceGenerator.generate(i -> i.creationDate(searchStartDate.minusDays(1))));
        final Invoice invoiceCreatedAfterEndDate = storageHelper.store(InvoiceGenerator.generate(i -> i.creationDate(searchEndDate.plusDays(2))));
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        final QdFilterCategory creationDateCategory = new QdFilterCategory(
                "creationDate", List.of(searchStartDate.format(formatter), searchEndDate.format(formatter)));
        final var filter = new QdFilter(List.of(creationDateCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(3)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(
                        invoiceCreatedAtStartDate.getId(),
                        invoiceCreatedAtEndDate.getId(),
                        invoiceCreatedInBetween.getId())
                .doesNotContain(
                        invoiceCreatedAfterEndDate.getId(),
                        invoiceCreatedBeforeStartDate.getId()
                               );
    }

    @Test
    void whenFilterWithBusinessPartner_thenReturnInvoiceWithRightBp() {
        final String businessPartnerIdToSearch = storedBusinessPartner.getId();
        final Invoice invoiceToFind = storageHelper.store(InvoiceGenerator.generate(i -> i.businessPartnerId(businessPartnerIdToSearch)));
        storageHelper.store(InvoiceGenerator.generate(i -> i.businessPartnerId("otherBp")));
        final QdFilterCategory bpCategory = new QdFilterCategory("businessPartner", List.of(businessPartnerIdToSearch));
        final var filter = new QdFilter(List.of(bpCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceToFind.getId());
    }

    @Test
    void whenFilterWithIntermediaryBusinessPartner_thenReturnInvoiceWithRightIntermediaryBp() {
        final BusinessPartner intermediaryBp = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("1000131749")));
        final Invoice invoiceToFind = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .intermediaryBusinessPartnerId(intermediaryBp.getId())));
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .intermediaryBusinessPartnerId("otherBp")));
        storageHelper.store(InvoiceGenerator.generate(i -> i.intermediaryBusinessPartnerId(null)));
        final QdFilterCategory intermediaryBpCategory = new QdFilterCategory("intermediaryBusinessPartner", List.of(intermediaryBp.getId()));
        final var filter = new QdFilter(List.of(intermediaryBpCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceToFind.getId());
    }

    @Test
    void whenFilterWithOfficeName_thenReturnInvoiceWithRightOffice() {
        final ControlOffice controlOffice = ControlOffice.NOIC;
        final Invoice invoiceToFind = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .office(controlOffice)));
        storageHelper.store(InvoiceGenerator.generate(i -> i.office(ControlOffice.BIEC)));
        final QdFilterCategory officeNameCategory = new QdFilterCategory("officeName", List.of(controlOffice.name()));
        final var filter = new QdFilter(List.of(officeNameCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceToFind.getId());
    }

    @Test
    void whenAllFiltersAreSet_thenReturnInvoiceWithMatchingFilters() {
        final BusinessPartner intermediaryBp = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("45677")));
        final ControlOffice controlOffice = ControlOffice.GDPC;
        final String businessPartnerId = storedBusinessPartner.getId();
        final LocalDateTime searchStartDate = LocalDateTime.now();
        final LocalDateTime searchEndDate = searchStartDate.plusHours(2);
        final Invoice invoiceToFind = storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(controlOffice)
                .businessPartnerId(businessPartnerId)
                .intermediaryBusinessPartnerId(intermediaryBp.getId())
                .creationDate(searchStartDate)));
        final Invoice invoiceWrongOffice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(ControlOffice.BIEC)
                .businessPartnerId(businessPartnerId)
                .intermediaryBusinessPartnerId(intermediaryBp.getId())
                .creationDate(searchStartDate)));
        final Invoice invoiceWrongBp = storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(controlOffice)
                .businessPartnerId("other")
                .intermediaryBusinessPartnerId(intermediaryBp.getId())
                .creationDate(searchStartDate)));
        final Invoice invoiceWrongIntermediaryBp = storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(controlOffice)
                .businessPartnerId(businessPartnerId)
                .intermediaryBusinessPartnerId("other")
                .creationDate(searchStartDate)));
        final Invoice invoiceWrongCreatedDate = storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(controlOffice)
                .businessPartnerId(businessPartnerId)
                .intermediaryBusinessPartnerId(intermediaryBp.getId())
                .creationDate(searchStartDate.minusDays(4))));

        final QdFilterCategory officeNameCategory = new QdFilterCategory("officeName", List.of(controlOffice.name()));
        final QdFilterCategory intermediaryBpCategory = new QdFilterCategory("intermediaryBusinessPartner", List.of(intermediaryBp.getId()));
        final QdFilterCategory bpCategory = new QdFilterCategory("businessPartner", List.of(businessPartnerId));
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        final QdFilterCategory creationDateCategory = new QdFilterCategory(
                "creationDate", List.of(searchStartDate.format(formatter), searchEndDate.format(formatter)));
        final var filter = new QdFilter(List.of(officeNameCategory, bpCategory, intermediaryBpCategory, creationDateCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceToFind.getId())
                .doesNotContain(invoiceWrongOffice.getId(), invoiceWrongBp.getId(), invoiceWrongIntermediaryBp.getId(), invoiceWrongCreatedDate.getId());
    }

    @Test
    void whenSearchStringIsSet_thenGetInvoicesWhereBusinessIdContainsSearchTerm() {
        final String businessId = "INVOICE_123";
        final Invoice invoiceToFind = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .businessId(businessId)));
        storageHelper.store(InvoiceGenerator.generate(i -> i.businessId("OTHER")));

        // Should find: businessId contains "123"
        var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, EMPTY_FILTER, "123");
        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceToFind.getId());

        // Should find: businessId contains "nvoIce_" (case-insensitive)
        result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, EMPTY_FILTER, "nvoIce_");
        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceToFind.getId());

        // Should NOT find: search term "some text INVOICE_123 more text" is not contained in businessId
        result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, EMPTY_FILTER, "some text INVOICE_123 more text");
        assertThat(result).isEmpty();

        // Should NOT find: search term doesn't appear in any businessId
        result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, EMPTY_FILTER, "NOTFOUND");
        assertThat(result).isEmpty();
    }

    @Test
    void whenBusinessPartnerOfOneInvoiceDoesNotExist_thenReturnBusinessPartnerNotFoundException() {
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId("not_existing")));

        assertThrows(BusinessPartnerNotFoundException.class,
                     () -> serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, EMPTY_FILTER, ""));
    }

    @Test
    void whenIntermediaryBusinessPartnerOfOneInvoiceIsSetButDoesNotExist_thenReturnBusinessPartnerNotFoundException() {
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .intermediaryBusinessPartnerId("not_existing")));

        assertThrows(BusinessPartnerNotFoundException.class,
                     () -> serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, EMPTY_FILTER, ""));
    }

    @Test
    void whenFilterWithBillableKind_thenReturnInvoicesWithMatchingBillableKind() {
        final Invoice orderInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.ORDER)));
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.APPLICATION)));
        final QdFilterCategory billableKindCategory = new QdFilterCategory("billableKind", List.of("ORDER"));
        final var filter = new QdFilter(List.of(billableKindCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(1)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(orderInvoice.getId());
    }

    @Test
    void whenFilterWithCreationDateStartOnly_thenReturnInvoicesFromStartDate() {
        final LocalDateTime searchStartDate = LocalDateTime.of(2024, 4, 10, 0, 0);
        final Invoice invoiceAfterStart = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .creationDate(searchStartDate.plusDays(10))));
        final Invoice invoiceBeforeStart = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .creationDate(searchStartDate.minusDays(1))));
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        final QdFilterCategory creationDateCategory = new QdFilterCategory(
                "creationDate", List.of(searchStartDate.format(formatter), ""));
        final var filter = new QdFilter(List.of(creationDateCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceAfterStart.getId())
                .doesNotContain(invoiceBeforeStart.getId());
    }

    @Test
    void whenFilterWithCreationDateEndOnly_thenReturnInvoicesUpToEndDate() {
        final LocalDateTime searchEndDate = LocalDateTime.of(2024, 4, 15, 0, 0);
        final Invoice invoiceBeforeEnd = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .creationDate(searchEndDate.minusDays(1))));
        final Invoice invoiceAfterEnd = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .creationDate(searchEndDate.plusDays(5))));
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        final QdFilterCategory creationDateCategory = new QdFilterCategory(
                "creationDate", List.of("", searchEndDate.format(formatter)));
        final var filter = new QdFilter(List.of(creationDateCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceBeforeEnd.getId())
                .doesNotContain(invoiceAfterEnd.getId());
    }

    @Test
    void whenFilterWithMultipleOffices_thenReturnInvoicesMatchingAnyOfThem() {
        final Invoice invoiceBasc = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .office(ControlOffice.BASC)));
        final Invoice invoiceCfec = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .office(ControlOffice.CFEC)));
        final Invoice invoiceCdfc = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .office(ControlOffice.CDFC)));
        final QdFilterCategory officeCategory = new QdFilterCategory("officeName", List.of("BASC", "CFEC"));
        final var filter = new QdFilter(List.of(officeCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(2)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(invoiceBasc.getId(), invoiceCfec.getId())
                .doesNotContain(invoiceCdfc.getId());
    }

    @Test
    void whenFilterWithMultipleBillableKinds_thenReturnInvoicesMatchingAnyOfThem() {
        final Invoice orderInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.ORDER)));
        final Invoice applicationInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(storedBusinessPartner.getId())
                .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.APPLICATION)));
        final QdFilterCategory billableKindCategory = new QdFilterCategory("billableKind", List.of("ORDER", "APPLICATION"));
        final var filter = new QdFilter(List.of(billableKindCategory));

        final var result = serviceUnderTest.searchByAuthInfoFilterAndBusinessId(CAN_ACCESS_ALL, filter, "");

        assertThat(result)
                .hasSize(2)
                .map(InvoiceDetails::invoice)
                .map(Invoice::getId)
                .contains(orderInvoice.getId(), applicationInvoice.getId());
    }

}