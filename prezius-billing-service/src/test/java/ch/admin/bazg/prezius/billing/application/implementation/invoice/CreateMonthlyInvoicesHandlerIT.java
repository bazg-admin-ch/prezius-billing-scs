package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CreateMonthlyInvoicesHandlerIT extends ITBase {

    private final CreateMonthlyInvoicesHandler handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenFiveItemsFromDifferentBpsIntermediaryBpsAndOfficeExist_thenCreateFourInvoicesPerBpAndOffice() {
        final var office1 = ControlOffice.BASC;
        final var office2 = ControlOffice.GDPC;
        final var businessPartner1 = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("BP_1")));
        final var businessPartner2 = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("BP_2")));
        final var intermediaryBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("IBP")));
        final var invoiceItemWithInvoice = InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(ControlOffice.NOIC)
                .businessPartnerId("other"));
        storageHelper.store(InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItemWithInvoice))));

        final var invoiceItem1 = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(office1)
                .businessPartnerId(businessPartner1.getId())));
        final var invoiceItem2 = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(office1)
                .businessPartnerId(businessPartner1.getId())));
        final var invoiceItem3 = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(office2)
                .intermediaryBusinessPartnerId(intermediaryBusinessPartner.getId())
                .businessPartnerId(businessPartner1.getId())));
        final var invoiceItem4 = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(office2)
                .intermediaryBusinessPartnerId(null)
                .businessPartnerId(businessPartner1.getId())));
        final var invoiceItem5 = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(office2)
                .businessPartnerId(businessPartner2.getId())));
        assertThat(invoiceRepository.count()).isEqualTo(1);

        this.handlerUnderTest.processAll();

        final int expectedNewInvoiceCount = 4;
        final var foundInvoices = invoiceRepository.findAll();
        assertThat(foundInvoices).hasSize(1 + expectedNewInvoiceCount);

        final var invoiceOfBp1Office1 = this.assertInvoiceExistsForBpsAndOfficeWithGivenInvoiceItems(
                foundInvoices, office1, businessPartner1, null, List.of(invoiceItem1, invoiceItem2));
        final var invoiceOfBp1Office2WithIntermediary = this.assertInvoiceExistsForBpsAndOfficeWithGivenInvoiceItems(
                foundInvoices, office2, businessPartner1, intermediaryBusinessPartner, List.of(invoiceItem3));
        final var invoiceOfBp1Office2WithoutIntermediary = this.assertInvoiceExistsForBpsAndOfficeWithGivenInvoiceItems(
                foundInvoices, office2, businessPartner1, null, List.of(invoiceItem4));
        final var invoiceOfBp2Office2 = this.assertInvoiceExistsForBpsAndOfficeWithGivenInvoiceItems(
                foundInvoices, office2, businessPartner2, null, List.of(invoiceItem5));

        final ArgumentCaptor<Invoice> invoiceArgumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        final ArgumentCaptor<BusinessPartner> businessPartnerArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<BusinessPartner> intermediaryBusinessPartnerArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        verify(publishTransactionalEventsPort, times(expectedNewInvoiceCount)).publishCreateSalesOrderCommand(
                invoiceArgumentCaptor.capture(), businessPartnerArgumentCaptor.capture(), intermediaryBusinessPartnerArgumentCaptor.capture(), eq(false), eq(false));
        verify(publishTransactionalEventsPort, times(expectedNewInvoiceCount)).publishInvoiceCreatedEvent(invoiceArgumentCaptor.capture());
        assertThat(invoiceArgumentCaptor.getAllValues())
                .hasSize(expectedNewInvoiceCount * 2) // two events are published per event
                .allSatisfy(invoice ->
                    assertThat(invoice.getId()).isIn(
                            invoiceOfBp1Office1.getId(),
                            invoiceOfBp1Office2WithIntermediary.getId(),
                            invoiceOfBp1Office2WithoutIntermediary.getId(),
                            invoiceOfBp2Office2.getId())
                );

    }

    private Invoice assertInvoiceExistsForBpsAndOfficeWithGivenInvoiceItems(
            final List<Invoice> foundInvoices,
            final ControlOffice office,
            final BusinessPartner businessPartner,
            final BusinessPartner intermediaryBusinessPartner,
            final List<InvoiceItem> invoiceItems
            ) {
        final String intermediaryBusinessPartnerId = intermediaryBusinessPartner != null ? intermediaryBusinessPartner.getId() : null;
        final var filteredInvoice = foundInvoices.stream()
                                                     .filter(i -> i.getBusinessPartnerId().equals(businessPartner.getId()))
                                                     .filter(i -> i.getOffice().equals(office))
                                                     .filter(i -> isIntermediaryBusinessPartnerNullOrMatching(intermediaryBusinessPartnerId, i.getIntermediaryBusinessPartnerId()))
                                                     .findFirst().orElseThrow();

        this.assertInvoice(filteredInvoice, office, businessPartner, intermediaryBusinessPartnerId, invoiceItems);
        return filteredInvoice;
    }

    private boolean isIntermediaryBusinessPartnerNullOrMatching(final String givenIntermediaryId, final String actualId) {
        return (givenIntermediaryId == null && actualId == null) || Objects.equals(givenIntermediaryId, actualId);
    }

    @Test
    void whenItemsAfterCutoffDateExist_thenIgnoreThemAndCreateInvoiceOnlyForItemsInCutoffDate() {
        final var cutoffDate = LocalDateTime.now().plusMinutes(2);
        final var office1 = ControlOffice.BASC;
        final var office2 = ControlOffice.GDPC;
        final var businessPartner1 = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("BP_1")));

        final var invoiceItemBeforeCutoffDate = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(office1)
                .businessPartnerId(businessPartner1.getId())));
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .createdAt(cutoffDate.plusMinutes(1))
                .office(office2)
                .businessPartnerId(businessPartner1.getId())));

        this.handlerUnderTest.processUntilCutoffDate(cutoffDate);

        final var foundInvoices = invoiceRepository.findAll();
        assertThat(foundInvoices).hasSize(1);
        final var createdInvoice = foundInvoices.stream()
                                                     .filter(i -> i.getBusinessPartnerId().equals(businessPartner1.getId()))
                                                     .filter(i -> i.getOffice().equals(office1))
                                                     .findFirst().orElseThrow();
        this.assertInvoice(createdInvoice, office1, businessPartner1, null, List.of(invoiceItemBeforeCutoffDate));

        final ArgumentCaptor<Invoice> invoiceArgumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        final ArgumentCaptor<BusinessPartner> businessPartnerArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final ArgumentCaptor<BusinessPartner> intermediaryusinessPartnerArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                invoiceArgumentCaptor.capture(), businessPartnerArgumentCaptor.capture(), intermediaryusinessPartnerArgumentCaptor.capture(), eq(true), eq(false));
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoiceArgumentCaptor.capture());
        assertThat(invoiceArgumentCaptor.getValue().getInvoiceItems()).hasSize(1);
        assertThat(invoiceArgumentCaptor.getValue().getInvoiceItems().getFirst().getId()).isEqualTo(invoiceItemBeforeCutoffDate.getId());
    }

    @Test
    void whenNoItemsWithoutInvoiceWithinCutoffDateExist_thenDoNothing() {
        final var businessPartner1 = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("BP_1")));
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i
                .businessPartnerId(businessPartner1.getId())));

        this.handlerUnderTest.processUntilCutoffDate(LocalDateTime.now().minusMinutes(1));

        assertThat(invoiceRepository.count()).isZero();
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @MockitoBean
    private Logger logger;

    @Test
    void whenRecoverCalled_thenDoNotThrowException() {
        assertDoesNotThrow(() -> handlerUnderTest.recover(new RuntimeException("Test Exception")));
    }

    @Test
    void whenCutoffDateIsNull_thenThrowException() {
        assertThrows(ConstraintViolationException.class, () -> this.handlerUnderTest.processUntilCutoffDate(null));
    }

    private void assertInvoice(
            final Invoice invoice,
            final ControlOffice expectedOffice,
            final BusinessPartner expectedBusinessPartner,
            final String expectedIntermediaryBusinessPartnerId,
            final List<InvoiceItem> expectedInvoiceItems
                              ) {
        final var invoiceItemIds = expectedInvoiceItems.stream().map(InvoiceItem::getId).toList();
        assertThat(invoice.getId()).isNotNull();
        assertThat(invoice.getBusinessId()).isNotNull();
        assertThat(invoice.getBillableKind()).isEqualTo(BillableKind.ORDER);
        assertThat(invoice.getPaymentTracking()).isEqualTo(Invoice.PaymentTracking.KNOWN);
        assertThat(invoice.getCreationDate())
                .isAfter(LocalDateTime.now().minusSeconds(10))
                .isBefore(LocalDateTime.now().plusMinutes(1));
        assertThat(invoice.getOffice()).isEqualTo(expectedOffice);
        assertThat(invoice.getBusinessPartnerId()).isEqualTo(expectedBusinessPartner.getId());
        assertThat(invoice.getIntermediaryBusinessPartnerId()).isEqualTo(expectedIntermediaryBusinessPartnerId);
        assertThat(invoice.getSalesDocumentId()).isNull();
        assertThat(invoice.getExternalInvoiceId()).isNull();
        assertThat(invoice.getExternalInvoiceDocumentId()).isNull();
        assertThat(invoice.getSequenceNumber()).isPositive();
        assertThat(invoice.getInvoiceItems()).hasSameSizeAs(expectedInvoiceItems);
        assertThat(invoice.getInvoiceItems().stream().allMatch(item -> invoiceItemIds.contains(item.getId()))).isTrue();
    }

}