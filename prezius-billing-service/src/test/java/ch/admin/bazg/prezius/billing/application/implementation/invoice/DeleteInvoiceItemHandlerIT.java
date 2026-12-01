package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceRepository;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceItemRepository;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class DeleteInvoiceItemHandlerIT extends ITBase {

    private final InvoiceItemRepository invoiceItemRepository;
    private final InvoiceRepository invoiceRepository;
    private final DeleteInvoiceItemHandler handlerUnderTest;

    @Test
    void whenNoInvoiceItemExistForBillableBusinessId_thenNothingIsDeleted() {
        this.storageHelper.store(InvoiceItemGenerator.generateForHallmarking());
        assertThat(invoiceItemRepository.count()).isEqualTo(1);

        handlerUnderTest.process(UUID.randomUUID(), BillableKind.ORDER);

        assertThat(invoiceItemRepository.count()).isEqualTo(1);
    }

    @Test
    void whenReferencedInvoiceItemHasNoInvoice_thenDelete() {
        final var invoiceItemToDelete = this.storageHelper.store(InvoiceItemGenerator.generateForHallmarking());
        assertThat(invoiceItemRepository.count()).isEqualTo(1);

        handlerUnderTest.process(invoiceItemToDelete.getBillableId(), BillableKind.ORDER);

        assertThat(invoiceItemRepository.count()).isZero();
    }

    @Test
    void whenReferencedInvoiceItemHasAnInvoiceWithMultipleInvoiceItems_thenDeleteOnlyInvoiceItem() {
        final var invoiceWithTwoItems = storageHelper.store(
                InvoiceGenerator.generate(i -> i.invoiceItems(new ArrayList<>(Arrays.asList(InvoiceItemGenerator.generateForHallmarking(), InvoiceItemGenerator.generateForHallmarking())))));
        final var invoiceItemToDelete = invoiceWithTwoItems.getInvoiceItems().get(0);
        final var invoiceItemShouldNotBeDeleted = invoiceWithTwoItems.getInvoiceItems().get(1);
        assertThat(invoiceItemRepository.count()).isEqualTo(2);
        assertThat(invoiceRepository.count()).isEqualTo(1);

        handlerUnderTest.process(invoiceItemToDelete.getBillableId(), BillableKind.ORDER);

        final var allItems = invoiceItemRepository.findAll();
        assertThat(allItems)
                .map(InvoiceItem::getId)
                .contains(invoiceItemShouldNotBeDeleted.getId())
                .hasSize(1);
        assertThat(invoiceRepository.count()).isEqualTo(1);
    }

    @Test
    void whenReferencedInvoiceItemHasAnInvoiceWithJustOneInvoiceItem_thenDeleteInvoiceItemAndCorrespondingInvoice() {
        final var invoiceWithOneItems = storageHelper.store(
                InvoiceGenerator.generate(i -> i.invoiceItems(new ArrayList<>(Collections.singletonList(InvoiceItemGenerator.generateForHallmarking())))));
        final var invoiceItemToDelete = invoiceWithOneItems.getInvoiceItems().getFirst();

        assertThat(invoiceItemRepository.count()).isEqualTo(1);
        assertThat(invoiceRepository.count()).isEqualTo(1);

        handlerUnderTest.process(invoiceItemToDelete.getBillableId(), BillableKind.ORDER);

        assertThat(invoiceItemRepository.count()).isZero();
        assertThat(invoiceRepository.count()).isZero();
    }

    @Test
    void whenLastInvoiceItemOfCanceledInvoiceWithCorrectionIsDeleted_thenKeepInvoiceWithCorrection() {
        final var correctionSnapshot = new PositionCorrectionSnapshot(
                List.of(new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.TEN, BigDecimal.ZERO)));
        final var invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId("261111-PMIC-08-000001")
                        .referencedSapSalesOrderId("0531811852")
                        .positionCorrectionSnapshot(correctionSnapshot)
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build())
                .invoiceItems(new ArrayList<>(Collections.singletonList(InvoiceItemGenerator.generateForHallmarking())))));
        final var invoiceItemToDelete = invoice.getInvoiceItems().getFirst();

        handlerUnderTest.process(invoiceItemToDelete.getBillableId(), BillableKind.ORDER);

        assertThat(invoiceItemRepository.count()).isZero();
        final var keptInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(keptInvoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(keptInvoice.getCorrection().getBusinessId()).isEqualTo("261111-PMIC-08-000001");
        assertThat(keptInvoice.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
    }

}
