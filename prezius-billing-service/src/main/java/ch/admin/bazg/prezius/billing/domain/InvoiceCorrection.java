package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.domain.domainservice.BusinessIdGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
@Builder(toBuilder = true)
public class InvoiceCorrection {

    @Column(name = "correction_sales_order_request_id")
    private UUID salesOrderRequestId;

    @Column(name = "correction_business_id")
    private String businessId;

    @Column(name = "correction_sap_sales_order_id")
    private String sapSalesOrderId;

    @Column(name = "correction_sales_order_created_at")
    private LocalDateTime salesOrderCreatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "correction_status")
    private InvoiceCorrectionStatus status;

    @Column(name = "correction_referenced_sap_sales_order_id")
    private String referencedSapSalesOrderId;

    @Column(name = "correction_external_invoice_id")
    private String externalInvoiceId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "position_correction_snapshot")
    private PositionCorrectionSnapshot positionCorrectionSnapshot;

    public static InvoiceCorrection createNew(final UUID salesOrderRequestId) {
        final InvoiceCorrection correction = new InvoiceCorrection();
        correction.salesOrderRequestId = salesOrderRequestId;
        return correction;
    }

    public static InvoiceCorrection createNew(
            final ControlOffice office,
            final String referencedSapSalesOrderId,
            final PositionCorrectionSnapshot positionCorrectionSnapshot) {
        final InvoiceCorrection correction = new InvoiceCorrection();
        correction.salesOrderRequestId = UUID.randomUUID();
        correction.businessId = BusinessIdGenerator.generateCorrectionBusinessId(office.getCode(), LocalDateTime.now());
        correction.status = InvoiceCorrectionStatus.REQUESTED;
        correction.referencedSapSalesOrderId = referencedSapSalesOrderId;
        correction.positionCorrectionSnapshot = positionCorrectionSnapshot;
        return correction;
    }

    public boolean isEmpty() {
        return salesOrderRequestId == null
                && businessId == null
                && sapSalesOrderId == null
                && salesOrderCreatedAt == null
                && status == null
                && referencedSapSalesOrderId == null
                && positionCorrectionSnapshot == null;
    }

    public boolean hasCorrection() {
        return !isEmpty();
    }

    public boolean hasResendableData() {
        return businessId != null
                && positionCorrectionSnapshot != null
                && positionCorrectionSnapshot.updatedPositions() != null
                && !positionCorrectionSnapshot.updatedPositions().isEmpty();
    }

    public void recordSalesOrderCreated(final String sapSalesOrderId) {
        if (this.status == InvoiceCorrectionStatus.SALES_ORDER_CREATED) {
            if (!Objects.equals(this.sapSalesOrderId, sapSalesOrderId)) {
                log.warn("Correction {} is already acknowledged with SAP sales order {}, ignoring different SAP sales order {}",
                        salesOrderRequestId, this.sapSalesOrderId, sapSalesOrderId);
            }
            return;
        }
        this.sapSalesOrderId = sapSalesOrderId;
        this.salesOrderCreatedAt = LocalDateTime.now();
        this.status = InvoiceCorrectionStatus.SALES_ORDER_CREATED;
    }

    public void recordSalesOrderRejected() {
        if (this.status == InvoiceCorrectionStatus.SALES_ORDER_CREATED) {
            log.warn("Ignoring rejection of correction {} which already has SAP sales order {}", salesOrderRequestId, this.sapSalesOrderId);
            return;
        }
        this.status = InvoiceCorrectionStatus.REJECTED;
    }

    public void markRetryRequested() {
        this.status = InvoiceCorrectionStatus.REQUESTED;
    }

    public void recordExternalInvoiceId(final String externalInvoiceId) {
        this.externalInvoiceId = externalInvoiceId;
    }
}
