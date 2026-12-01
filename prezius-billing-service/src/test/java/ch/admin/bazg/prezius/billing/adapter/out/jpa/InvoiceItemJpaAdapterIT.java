package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class InvoiceItemJpaAdapterIT extends ITPersistenceBase {

    private final InvoiceItemRepository invoiceItemRepository;
    private final InvoiceRepository invoiceRepository;
    private final HallmarkingBillingRepository hallmarkingBillingRepository;
    private final AnalysisBillingRepository analysisBillingRepository;
    private final InvoiceItemJpaAdapter adapterUnderTest;
    private final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();

    @Test
    void delete_whenInvoiceItemHasInvoice_thenDeleteSingleInvoiceItem() {
        final List<InvoiceItem> invoiceItems = new ArrayList<>();
        invoiceItems.add(InvoiceItemGenerator.generateForHallmarking());
        invoiceItems.add(InvoiceItemGenerator.generateForHallmarking());
        final var invoiceWithTwoItems = storageHelper.store(InvoiceGenerator.generate(i -> i.invoiceItems(invoiceItems)));
        final var invoiceItem1 = invoiceWithTwoItems.getInvoiceItems().get(0);
        final var invoiceItem2 = invoiceWithTwoItems.getInvoiceItems().get(1);

        adapterUnderTest.delete(invoiceItem1);

        final var allItems = invoiceItemRepository.findAll();
        assertThat(allItems)
                .hasSize(1)
                .contains(invoiceItem2);
        final var foundInvoice = invoiceRepository.findById(invoiceWithTwoItems.getId());
        assertThat(foundInvoice).isPresent();
        assertThat(foundInvoice.get().getInvoiceItems()).hasSize(1);
    }

    @Test
    void delete_whenInvoiceItemWithHallmarkingBillingHasNoInvoice_thenDeleteSingleInvoiceItem() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForHallmarking(b -> b.hallmarkingPositions(List.of(billingPositionGenerator.generateForHallmarking())));
        final var storedInvoiceItemWithoutInvoice = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        adapterUnderTest.delete(storedInvoiceItemWithoutInvoice);

        final var allItems = invoiceItemRepository.findAll();
        assertThat(allItems)
                .isEmpty();
    }

    @Test
    void delete_whenInvoiceItemWithAnalysisBillingHasNoInvoice_thenDeleteSingleInvoiceItem() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForAnalysis(b -> b.analysisPositions(List.of(billingPositionGenerator.generateForAnalysis())));
        final var storedInvoiceItemWithoutInvoice = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        adapterUnderTest.delete(storedInvoiceItemWithoutInvoice);

        final var allItems = invoiceItemRepository.findAll();
        assertThat(allItems)
                .isEmpty();
    }

    @Test
    void getByBillableIdAndKind_whenInvoiceItemExist_thenReturnInvoiceItem() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForHallmarking(b -> b.hallmarkingPositions(List.of(billingPositionGenerator.generateForHallmarking())));
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        final var found = adapterUnderTest.getByBillableIdAndKind(billableId, BillableKind.ORDER);

        assertThat(found)
                .isPresent()
                .contains(storedInvoiceItem);
    }

    @Test
    void getByBillableId_whenInvoiceItemDoesExistWithOtherBillableKind_thenReturnEmpty() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForHallmarking(b -> b.hallmarkingPositions(List.of(billingPositionGenerator.generateForHallmarking())));
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        final var found = adapterUnderTest.getByBillableIdAndKind(billableId, BillableKind.APPLICATION);

        assertThat(found).isEmpty();
    }

    @Test
    void store_whenInvoiceItemHasHallmarkingBilling_thenSaveBoth() {
        final var invoiceItemWithBilling = InvoiceItemGenerator.generateForHallmarking(i -> i
                        .billing(BillingGenerator.generateForHallmarking(b -> b.hallmarkingPositions(List.of(billingPositionGenerator.generateForHallmarking()))))
                                                                                      );

        final var stored = adapterUnderTest.store(invoiceItemWithBilling);

        final var foundInvoiceItem = invoiceItemRepository.findById(stored.getId());
        assertThat(foundInvoiceItem).isPresent();
        assertThat(foundInvoiceItem.get().getBilling().getId()).isEqualTo(stored.getBilling().getId());
        final var foundBilling = hallmarkingBillingRepository.findById(stored.getBilling().getId());
        assertThat(foundBilling).isPresent();
        assertThat(foundBilling.get().getInvoiceItem().getId()).isEqualTo(stored.getId());
        assertThat(foundBilling.get().getHallmarkingPositions()).hasSize(1);
        assertThat(foundBilling.get().getHallmarkingPositions().getFirst().getId()).isNotNull();
        assertThat(foundBilling.get().getHallmarkingPositions().getFirst().getBilling()).isEqualTo(foundBilling.get());
    }

    @Test
    void store_whenInvoiceItemHasAnalysisBilling_thenSaveBoth() {
        final var invoiceItemWithBilling = InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .billing(BillingGenerator.generateForAnalysis(
                                b -> b.analysisPositions(List.of(billingPositionGenerator.generateForAnalysis())))));

        final var stored = adapterUnderTest.store(invoiceItemWithBilling);

        final var foundInvoiceItem = invoiceItemRepository.findById(stored.getId());
        assertThat(foundInvoiceItem).isPresent();
        assertThat(foundInvoiceItem.get().getBilling().getId()).isEqualTo(stored.getBilling().getId());
        final var foundBilling = analysisBillingRepository.findById(stored.getBilling().getId());
        assertThat(foundBilling).isPresent();
        assertThat(foundBilling.get().getInvoiceItem().getId()).isEqualTo(stored.getId());
        assertThat(foundBilling.get().getAnalysisPositions()).hasSize(1);
        assertThat(foundBilling.get().getAnalysisPositions().getFirst().getId()).isNotNull();
        assertThat(foundBilling.get().getAnalysisPositions().getFirst().getBilling()).isEqualTo(foundBilling.get());
    }

    @Test
    void store_whenInvoiceItemHasNoBilling_thenSaveOnlyInvoiceItem() {
        final var invoiceItemWithoutBilling = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(null));

        final var stored = adapterUnderTest.store(invoiceItemWithoutBilling);

        final var foundInvoiceItem = invoiceItemRepository.findById(stored.getId());
        assertThat(foundInvoiceItem).isPresent();
        assertThat(foundInvoiceItem.get().getBilling()).isNull();
    }

    @Test
    void getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual_whenInvoicesAreExistent_thenReturnList() {
        final var cutoffDate = LocalDateTime.now();
        final var invoiceItemWithItemNullAndBeforeCutoffDate = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .invoice(null)
                        .createdAt(cutoffDate.minusMinutes(1))));
        final var invoiceItemWithItemNullAndAfterCutoffDate = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .invoice(null)
                        .createdAt(cutoffDate.plusMinutes(1))));
        final var storedInvoice = InvoiceGenerator.generate(
                i -> i
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForHallmarking(item -> item.createdAt(cutoffDate.minusMinutes(1)))))
                                                           );
        final var invoiceItemWithInvoice = storedInvoice.getInvoiceItems().getFirst();

        final var foundList = adapterUnderTest.getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual(cutoffDate);

        assertThat(foundList)
                .hasSize(1)
                .map(InvoiceItem::getId)
                .contains(
                        invoiceItemWithItemNullAndBeforeCutoffDate.getId())
                .doesNotContain(invoiceItemWithItemNullAndAfterCutoffDate.getId(), invoiceItemWithInvoice.getId());
    }

}
