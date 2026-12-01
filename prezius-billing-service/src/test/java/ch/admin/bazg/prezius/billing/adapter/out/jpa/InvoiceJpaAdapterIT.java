package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.exception.CorrectionBusinessIdCollisionException;
import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class InvoiceJpaAdapterIT extends ITPersistenceBase {

    private final InvoiceItemRepository invoiceItemRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceJpaAdapter adapterUnderTest;

    private Invoice invoiceWithTwoItems;
    private static final int BEFORE_TOTAL_INVOICE_COUNT = 1;

    @BeforeEach
    void setup() {
        this.invoiceWithTwoItems = storageHelper.store(
                InvoiceGenerator.generate(i -> i.invoiceItems(List.of(InvoiceItemGenerator.generateForHallmarking(), InvoiceItemGenerator.generateForHallmarking()))));
    }

    @Test
    void findAll_whenOneInvoicesPresent_thenReturnIt() {
        final Specification<Invoice> specification = Specification.unrestricted();
        final List<Invoice> foundInvoices = adapterUnderTest.findAll(specification);
        assertThat(foundInvoices).hasSize(BEFORE_TOTAL_INVOICE_COUNT);
    }

    @Test
    void deleteIfNoItems_whenInvoiceHasItems_thenInvoiceNotDeleted() {
        assertThat(invoiceRepository.count()).isEqualTo(BEFORE_TOTAL_INVOICE_COUNT);

        adapterUnderTest.deleteIfNoItems(invoiceWithTwoItems);

        final var allInvoices = invoiceRepository.findAll();
        assertThat(allInvoices)
                .hasSize(BEFORE_TOTAL_INVOICE_COUNT)
                .contains(invoiceWithTwoItems);
        assertThat(invoiceItemRepository.count()).isEqualTo(2);
    }

    @Test
    void deleteIfNoItems_whenInvoiceHasNoItems_thenInvoiceDeleted() {
        final var invoiceWithoutItems = this.storageHelper.store(InvoiceGenerator.generate(i -> i.invoiceItems(List.of())));
        assertThat(invoiceRepository.count()).isEqualTo(BEFORE_TOTAL_INVOICE_COUNT + 1);

        adapterUnderTest.deleteIfNoItems(invoiceWithoutItems);

        final var allInvoices = invoiceRepository.findAll();
        assertThat(allInvoices)
                .hasSize(BEFORE_TOTAL_INVOICE_COUNT)
                .doesNotContain(invoiceWithoutItems);
    }

    @Test
    void findById_whenInvoiceExists_thenReturnInvoice() {
        final var result = adapterUnderTest.findById(this.invoiceWithTwoItems.getId());

        assertThat(result)
                .isPresent()
                .contains(this.invoiceWithTwoItems);
    }

    @Test
    void findById_whenInvoiceDoesNotExist_thenReturnEmpty() {
        final var result = adapterUnderTest.findById(UUID.randomUUID());

        assertThat(result)
                .isEmpty();
    }

    @Test
    void findBySalesDocument_whenInvoiceExists_thenReturnInvoice() {
        final var result = adapterUnderTest.findBySalesDocument(this.invoiceWithTwoItems.getSalesDocumentId());

        assertThat(result)
                .isPresent()
                .contains(this.invoiceWithTwoItems);
    }

    @Test
    void findBySalesDocument_whenInvoiceDoesNotExist_thenReturnEmpty() {
        final var result = adapterUnderTest.findBySalesDocument(UUID.randomUUID().toString());

        assertThat(result)
                .isEmpty();
    }

    @Test
    void findByBusinessId_whenInvoiceExists_thenReturnInvoice() {
        final var result = adapterUnderTest.findByBusinessId(this.invoiceWithTwoItems.getBusinessId());

        assertThat(result)
                .isPresent()
                .contains(this.invoiceWithTwoItems);
    }

    @Test
    void findByBusinessId_whenInvoiceDoesNotExist_thenReturnEmpty() {
        final var result = adapterUnderTest.findByBusinessId(UUID.randomUUID().toString());

        assertThat(result)
                .isEmpty();
    }

    @Test
    void findByExternalInvoiceId_whenInvoiceExists_thenReturnInvoice() {
        final var result = adapterUnderTest.findByExternalInvoiceId(this.invoiceWithTwoItems.getExternalInvoiceId());

        assertThat(result)
                .isPresent()
                .contains(this.invoiceWithTwoItems);
    }

    @Test
    void findByExternalInvoiceId_whenInvoiceDoesNotExist_thenReturnEmpty() {
        final var result = adapterUnderTest.findByExternalInvoiceId(UUID.randomUUID().toString());

        assertThat(result)
                .isEmpty();
    }

    @Test
    void findByCorrectionSalesOrderId_whenInvoiceExists_thenReturnInvoice() {
        final var correctionSalesOrderId = UUID.randomUUID();
        final var correctionInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i.invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))
                                                            .correctionSalesOrderId(correctionSalesOrderId))
                           );


        final var result = adapterUnderTest.findByCorrectionSalesOrderId(correctionSalesOrderId);

        assertThat(result)
                .isPresent()
                .contains(correctionInvoice);
    }

    @Test
    void findByCorrectionSalesOrderId_whenCorrectionWithSnapshotIsStored_thenReturnCorrectionWithSnapshotAndBothRequestIdColumnsPopulated() {
        final var correctionRequestId = UUID.randomUUID();
        final var snapshot = new PositionCorrectionSnapshot(List.of(
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.valueOf(100), BigDecimal.ZERO)));
        final var stored = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(correctionRequestId)
                        .businessId("260330-PMIC-00-555555")
                        .status(InvoiceCorrectionStatus.SALES_ORDER_CREATED)
                        .sapSalesOrderId("SAP-EMC-DOC")
                        .positionCorrectionSnapshot(snapshot)
                        .build())
                .invoiceItems(List.of(InvoiceItemGenerator.generateForHallmarking()))));

        final var found = adapterUnderTest.findByCorrectionSalesOrderId(correctionRequestId).orElseThrow();

        assertThat(stored.getCorrectionSalesOrderId()).isEqualTo(correctionRequestId);
        assertThat(stored.getCorrection().getSalesOrderRequestId()).isEqualTo(correctionRequestId);
        assertThat(found.getId()).isEqualTo(stored.getId());
        assertThat(found.getCorrection().getPositionCorrectionSnapshot().updatedPositions()).hasSize(1);
        assertThat(found.getCorrection().getPositionCorrectionSnapshot().updatedPositions().getFirst().feeRubric())
                .isEqualTo(FeeRubric.HALLMARKING);
    }

    @Test
    void findByCorrectionSalesOrderId_whenInvoiceDoesNotExist_thenReturnEmpty() {
        final var result = adapterUnderTest.findByCorrectionSalesOrderId(UUID.randomUUID());

        assertThat(result)
                .isEmpty();
    }

    @Test
    void store_whenInvoiceItemsArePresent_thenSaveInvoice() {
        final var invoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.invoice(null)));
        final var invoiceToSave = InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItem)));

        final var result = adapterUnderTest.store(invoiceToSave);

        final var foundInvoice = invoiceRepository.findById(result.getId());
        assertThat(foundInvoice).isPresent();
        assertThat(foundInvoice.get().getInvoiceItems()).hasSize(1);
        assertThat(foundInvoice.get().getInvoiceItems().getFirst().getId()).isEqualTo(result.getInvoiceItems().getFirst().getId());
        final var foundInvoiceItem = invoiceItemRepository.findById(result.getInvoiceItems().getFirst().getId());
        assertThat(foundInvoiceItem).isPresent();
        assertThat(foundInvoiceItem.get().getInvoice().getId()).isEqualTo(result.getId());
    }

    @Test
    void givenDuplicateCorrectionBusinessId_whenStoreCorrection_thenThrowCollisionException() {
        final String correctionBusinessId = "260330-PMIC-00-999999";
        adapterUnderTest.storeCorrection(InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId(correctionBusinessId)
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build())
                .invoiceItems(List.of())));
        final Invoice duplicate = InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId(correctionBusinessId)
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build())
                .invoiceItems(List.of()));

        assertThatThrownBy(() -> adapterUnderTest.storeCorrection(duplicate))
                .isInstanceOf(CorrectionBusinessIdCollisionException.class)
                .hasCauseInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void givenInvalidCorrectionBusinessId_whenStoreCorrection_thenPropagateIntegrityViolation() {
        final Invoice invoice = InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId("x".repeat(22))
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build())
                .invoiceItems(List.of()));

        assertThatThrownBy(() -> adapterUnderTest.storeCorrection(invoice))
                .isExactlyInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void givenDuplicateInvoiceBusinessId_whenStoreCorrection_thenPropagateIntegrityViolation() {
        final String businessId = "260330-PMIS-00-888888";
        adapterUnderTest.storeCorrection(InvoiceGenerator.generate(i -> i
                .businessId(businessId)
                .correction(null)
                .invoiceItems(List.of())));
        final Invoice duplicateBusinessIdInvoice = InvoiceGenerator.generate(i -> i
                .businessId(businessId)
                .correction(null)
                .invoiceItems(List.of()));

        assertThatThrownBy(() -> adapterUnderTest.storeCorrection(duplicateBusinessIdInvoice))
                .isExactlyInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void storeAll_whenInvoiceItemsArePresent_thenSaveInvoice() {
        final var invoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.invoice(null)));
        final var invoiceToSave = InvoiceGenerator.generate(i -> i.invoiceItems(List.of(invoiceItem)));

        final var resultList = adapterUnderTest.storeAll(List.of(invoiceToSave));

        assertThat(resultList).hasSize(1);
        final var foundInvoice = invoiceRepository.findById(resultList.getFirst().getId());
        assertThat(foundInvoice).isPresent();
        assertThat(foundInvoice.get().getInvoiceItems()).hasSize(1);
        assertThat(foundInvoice.get().getInvoiceItems().getFirst().getId()).isEqualTo(resultList.getFirst().getInvoiceItems().getFirst().getId());
        final var foundInvoiceItem = invoiceItemRepository.findById(resultList.getFirst().getInvoiceItems().getFirst().getId());
        assertThat(foundInvoiceItem).isPresent();
        assertThat(foundInvoiceItem.get().getInvoice().getId()).isEqualTo(resultList.getFirst().getId());
    }

    @Test
    void store_whenOptimisticLockingConflict_thenThrowOptimisticLockException() {
        // Given: An invoice is stored
        final var invoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.invoice(null)));
        final var invoiceItems = new ArrayList<>(List.of(invoiceItem));
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i.invoiceItems(invoiceItems)));
        final long originalVersion = storedInvoice.getVersion();

        // When: First transaction updates the invoice
        final var invoice1 = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
        invoice1.updateExternalInvoiceId("ext-inv-1");
        invoiceRepository.saveAndFlush(invoice1);

        // Then: Second transaction with old version throws OptimisticLockException
        final var generatedInvoice2WithOldVersion = InvoiceGenerator.generate(i -> i
                .id(storedInvoice.getId())
                .version(originalVersion)
                .invoiceItems(invoiceItems));
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> this.invoiceRepository.saveAndFlush(generatedInvoice2WithOldVersion));
    }

    @Test
    void findExpiredInvoices_whenMultipleInvoicesMatchCriteria_thenReturnAll() {
        final LocalDate today = LocalDate.now();
        final Invoice invoiceSalesOrderCreated = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                                                  .status(InvoiceStatus.SALES_ORDER_CREATED)
                                                  .paymentDueOn(today.minusDays(5))
                                                  .paidAt(null)
                                                  .invoiceItems(List.of())
                                         )
                                                    );
        final Invoice invoiceRejected = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                                                  .status(InvoiceStatus.REJECTED)
                                                  .paymentDueOn(today.minusDays(10))
                                                  .paidAt(null)
                                                  .invoiceItems(List.of())
                                         )
                                                    );

        final List<Invoice> result = adapterUnderTest.findExpiredInvoices(today);

        assertThat(result)
                .hasSize(2)
                .extracting(Invoice::getId)
                .containsExactlyInAnyOrder(invoiceSalesOrderCreated.getId(), invoiceRejected.getId());
    }

    @Test
    void findExpiredInvoices_whenNoExpiredInvoices_thenReturnEmpty() {
        final List<Invoice> result = adapterUnderTest.findExpiredInvoices(LocalDate.now());

        assertThat(result).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"CANCELED", "PAID", "REQUESTED"})
    void findExpiredInvoices_whenInvoiceIsPaidCanceledOrRequested_thenDoNotReturnIt(final InvoiceStatus invoiceStatus) {
        final LocalDate today = LocalDate.now();
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(invoiceStatus)
                        .paymentDueOn(today.minusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of())
                )
        );

        final List<Invoice> result = adapterUnderTest.findExpiredInvoices(today);

        assertThat(result).isEmpty();
    }

    @Test
    void findExpiredInvoices_whenInvoiceDueOnToday_thenDoNotReturnIt() {
        final LocalDate today = LocalDate.now();
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(today)
                        .paidAt(null)
                        .invoiceItems(List.of())
                )
        );

        final List<Invoice> result = adapterUnderTest.findExpiredInvoices(today);

        assertThat(result).isEmpty();
    }

    @Test
    void findExpiredInvoices_whenInvoiceDueInFuture_thenDoNotReturnIt() {
        final LocalDate today = LocalDate.now();
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(today.plusDays(5))
                        .paidAt(null)
                        .invoiceItems(List.of())
                )
        );

        final List<Invoice> result = adapterUnderTest.findExpiredInvoices(today);

        assertThat(result).isEmpty();
    }

    @Test
    void findExpiredInvoices_whenMixOfMatchingAndNonMatching_thenReturnOnlyMatching() {
        final LocalDate today = LocalDate.now();
        final Invoice expiredUnpaid = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(today.minusDays(3))
                        .paidAt(null)
                        .invoiceItems(List.of())
                )
        );
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(today.minusDays(3))
                        .paidAt(LocalDateTime.now())
                        .invoiceItems(List.of())
                )
        );
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.CANCELED)
                        .paymentDueOn(today.minusDays(3))
                        .paidAt(null)
                        .invoiceItems(List.of())
                )
        );
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(today.plusDays(5))
                        .paidAt(null)
                        .invoiceItems(List.of())
                )
        );

        final List<Invoice> result = adapterUnderTest.findExpiredInvoices(today);

        assertThat(result)
                .hasSize(1)
                .extracting(Invoice::getId)
                .containsExactly(expiredUnpaid.getId());
    }

}
