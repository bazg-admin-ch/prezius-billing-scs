package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class BillingJpaAdapterIT extends ITPersistenceBase {

    private final BillingJpaAdapter adapterUnderTest;

    private final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();
    private final BillingRepository billingRepository;

    @Test
    void getHallmarkingBillingByBillableId_whenInvoiceItemExist_thenReturnInvoiceItem() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForHallmarking(b -> b.hallmarkingPositions(List.of(billingPositionGenerator.generateForHallmarking())));
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        final var found = adapterUnderTest.getHallmarkingBillingByBillableId(billableId);

        assertThat(found)
                .isPresent()
                .contains(billing);
        assertThat(found.get().getBillingPositions()).hasSize(1);
        assertThat(found.get().getBillingPositions().getFirst().getPrice())
                .isEqualTo(storedInvoiceItem.getBilling().getBillingPositions().getFirst().getPrice());
    }

    @Test
    void getHallmarkingBillingByOrderId_whenAnalysisBillingExists_thenReturnEmpty() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForAnalysis();
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        final var found = adapterUnderTest.getHallmarkingBillingByBillableId(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    void getHallmarkingBillingByBillableId_whenInvoiceItemDoesNotExist_thenReturnEmpty() {
        final var found = adapterUnderTest.getHallmarkingBillingByBillableId(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    void getAnalysisBillingByBillableId_whenInvoiceItemExist_thenReturnInvoiceItem() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForAnalysis(b -> b.analysisPositions(List.of(billingPositionGenerator.generateForAnalysis())));
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        final var found = adapterUnderTest.getAnalysisBillingByBillableId(billableId);

        assertThat(found)
                .isPresent()
                .contains(billing);
        assertThat(found.get().getBillingPositions()).hasSize(1);
        assertThat(found.get().getBillingPositions().getFirst().getPrice())
                .isEqualTo(storedInvoiceItem.getBilling().getBillingPositions().getFirst().getPrice());
    }

    @Test
    void getAnalysisBillingByOrderId_whenHallmarkingBillingExists_thenReturnEmpty() {
        final var billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForHallmarking();
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(billableId).billing(billing)));

        final var found = adapterUnderTest.getAnalysisBillingByBillableId(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    void getAnalysisBillingByBillableId_whenInvoiceItemDoesNotExist_thenReturnEmpty() {
        final var found = adapterUnderTest.getAnalysisBillingByBillableId(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

}