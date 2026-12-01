package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceCorrectionTest {

    @Test
    void givenSalesOrderRequestId_whenCreateNew_thenSetSalesOrderRequestId() {
        final UUID requestId = UUID.randomUUID();

        final InvoiceCorrection correction = InvoiceCorrection.createNew(requestId);

        assertThat(correction.getSalesOrderRequestId()).isEqualTo(requestId);
        assertThat(correction.hasCorrection()).isTrue();
        assertThat(correction.isEmpty()).isFalse();
    }

    @Test
    void givenOfficeAndSnapshot_whenCreateNew_thenGenerateIdsAndSetRequestedStatus() {
        final String referencedOrderId = "DOC-001";
        final PositionCorrectionSnapshot snapshot = new PositionCorrectionSnapshot(List.of());

        final InvoiceCorrection correction = InvoiceCorrection.createNew(
                ControlOffice.CDFC, referencedOrderId, snapshot);

        assertThat(correction.getSalesOrderRequestId()).isNotNull();
        assertThat(correction.getBusinessId()).matches("\\d{6}-PMIC-09-\\d{6}");
        assertThat(correction.getReferencedSapSalesOrderId()).isEqualTo(referencedOrderId);
        assertThat(correction.getPositionCorrectionSnapshot()).isSameAs(snapshot);
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
    }

    @Test
    void givenEmptyCorrection_whenCheckEmptyAndHasCorrection_thenCorrectResults() {
        final InvoiceCorrection correction = new InvoiceCorrection();

        assertThat(correction.isEmpty()).isTrue();
        assertThat(correction.hasCorrection()).isFalse();
    }

    @Test
    void givenExistingCorrection_whenRecordSalesOrderCreated_thenUpdateStatusAndFields() {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(UUID.randomUUID());

        correction.recordSalesOrderCreated("SAP-12345");

        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.SALES_ORDER_CREATED);
        assertThat(correction.getSapSalesOrderId()).isEqualTo("SAP-12345");
        assertThat(correction.getSalesOrderCreatedAt()).isNotNull();
    }

    @Test
    void givenExistingCorrection_whenRecordSalesOrderRejected_thenUpdateStatus() {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(UUID.randomUUID());

        correction.recordSalesOrderRejected();

        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.REJECTED);
    }

    @Test
    void givenAcknowledgedCorrection_whenRecordSalesOrderCreatedWithSameSapId_thenNothingChanges() {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(UUID.randomUUID());
        correction.recordSalesOrderCreated("SAP-12345");
        final LocalDateTime createdAt = correction.getSalesOrderCreatedAt();

        correction.recordSalesOrderCreated("SAP-12345");

        assertThat(correction.getSapSalesOrderId()).isEqualTo("SAP-12345");
        assertThat(correction.getSalesOrderCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void givenAcknowledgedCorrection_whenRecordSalesOrderCreatedWithOtherSapId_thenKeepFirstSapId() {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(UUID.randomUUID());
        correction.recordSalesOrderCreated("SAP-12345");

        correction.recordSalesOrderCreated("SAP-99999");

        assertThat(correction.getSapSalesOrderId()).isEqualTo("SAP-12345");
        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.SALES_ORDER_CREATED);
    }

    @Test
    void givenRejectedCorrection_whenRecordSalesOrderCreated_thenAcknowledge() {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(UUID.randomUUID());
        correction.recordSalesOrderRejected();

        correction.recordSalesOrderCreated("SAP-12345");

        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.SALES_ORDER_CREATED);
        assertThat(correction.getSapSalesOrderId()).isEqualTo("SAP-12345");
    }

    @Test
    void givenAcknowledgedCorrection_whenRecordSalesOrderRejected_thenIgnoreRejection() {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(UUID.randomUUID());
        correction.recordSalesOrderCreated("SAP-12345");

        correction.recordSalesOrderRejected();

        assertThat(correction.getStatus()).isEqualTo(InvoiceCorrectionStatus.SALES_ORDER_CREATED);
        assertThat(correction.getSapSalesOrderId()).isEqualTo("SAP-12345");
    }
}
