package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceItemByBillableIdNotFoundException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetFinalizedAnalysisBillingHandlerIT extends ITBase {

    private final GetFinalizedAnalysisBillingHandler handlerUnderTest;

    @Test
    void whenBillingAndFeeExist_thenReturnOutput() {
        final var orderId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForAnalysis(b -> b.analysisPositions(List.of(billingPositionGenerator.generateForAnalysis())));
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(orderId).billing(billing)));
        final var storedFee = storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));

        final var result = handlerUnderTest.getByOrderId(orderId);

        assertThat(result.billing().getId()).isEqualTo(storedInvoiceItem.getBilling().getId());
        assertThat(result.billing().getBillingPositions()).hasSize(1);
        assertThat(result.billing().getBillingPositions().getFirst().getPrice()).isNotNull();
        assertThat(result.fee().getId()).isEqualTo(storedFee.getId());
    }

    @Test
    void whenFeeExistsWithoutBilling_thenThrowException() {
        final var orderId = UUID.randomUUID();
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(UUID.randomUUID())));
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));

        assertThrows(InvoiceItemByBillableIdNotFoundException.class, () -> handlerUnderTest.getByOrderId(orderId));
    }

    @Test
    void whenFeeDoesNotExist_thenThrowException() {
        final var orderId = UUID.randomUUID();

        assertThrows(FeeNotFoundException.class, () -> handlerUnderTest.getByOrderId(orderId));
    }

}