package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceItemTest {

    @Test
    void createNew_whenValidParams_thenCreateInvoiceItem() {
        final UUID billableId = UUID.randomUUID();
        final var billing = BillingGenerator.generateForHallmarking();
        final InvoiceItem newItem = InvoiceItem.createNew(
                "OID", billableId,
                billing, ControlOffice.GDPC,
                "bp", "ibp"
        );

        assertThat(newItem.getBillableId()).isEqualTo(billableId);
        assertThat(newItem.getBillableBusinessId()).isEqualTo("OID");
        assertThat(newItem.getBilling()).isEqualTo(billing);
        assertThat(newItem.getOffice()).isEqualTo(ControlOffice.GDPC);
        assertThat(newItem.getBusinessPartnerId()).isEqualTo("bp");
        assertThat(newItem.getIntermediaryBusinessPartnerId()).isEqualTo("ibp");
        assertThat(newItem.getCreatedAt())
                .isAfter(LocalDateTime.now().minusSeconds(1))
                        .isBefore(LocalDateTime.now().plusMinutes(1));
        assertThat(newItem.getId()).isNull();
        assertThat(newItem.getInvoice()).isNull();
    }

    @Test
    void getTotalCostsWithVat_whenBillingAvailable_thenReturnTotalCostWithVat() {
        final var totalCosts = BigDecimal.valueOf(567.40);
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(
                BillingGenerator.generateForHallmarkingWithCustomTotalCosts(b -> b.totalCostWithVat(totalCosts))));

        assertThat(invoiceItem.getTotalCostsWithVat()).isEqualTo(totalCosts);
    }

    @Test
    void getTotalCostsWithVat_whenNoBillingAvailable_thenReturnZero() {
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(null));

        assertThat(invoiceItem.getTotalCostsWithVat()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getTotalCostsNoVat_whenBillingAvailable_thenReturnTotalCostWithVat() {
        final var totalCosts = BigDecimal.valueOf(286.98);
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(BillingGenerator.generateForHallmarkingWithCustomTotalCosts(b -> b.totalCostNoVat(totalCosts))));

        assertThat(invoiceItem.getTotalCostsNoVat()).isEqualTo(totalCosts);
    }

    @Test
    void getTotalCostsNoVat_whenNoBillingAvailable_thenReturnZero() {
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(i -> i.billing(null));

        assertThat(invoiceItem.getTotalCostsNoVat()).isEqualTo(BigDecimal.ZERO);
    }

}