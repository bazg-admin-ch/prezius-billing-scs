package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.domain.domainservice.BusinessIdGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectCanceledInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectPendingSalesOrderException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.billing.domain.exception.ResendNotAllowedException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import static ch.admin.bazg.prezius.billing.domain.InvoiceStatus.SALES_ORDER_CREATED;

@Entity
@Table(name = "invoice")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@AllArgsConstructor(access = AccessLevel.PROTECTED) // For lombok builder
@Getter
@Builder(toBuilder = true)
public class Invoice {

    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.UUID)
    @Setter(AccessLevel.NONE)
    UUID id;

    private String businessId;
    @Enumerated(EnumType.STRING)
    private InvoiceStatus status;
    @Enumerated(EnumType.STRING)
    private BillableKind billableKind;
    private LocalDateTime creationDate;
    @Enumerated(EnumType.STRING)
    private ControlOffice office;
    @Column(name = "business_partner")
    private String businessPartnerId;
    @Column(name = "intermediary_business_partner")
    private String intermediaryBusinessPartnerId;
    @Column(name = "sales_document_id")
    private String sapSalesOrderId;
    private String externalInvoiceId;
    private String externalInvoiceDocumentId;
    @Enumerated(EnumType.STRING)
    private PaymentTracking paymentTracking;
    private LocalDateTime salesOrderCreatedAt;
    private LocalDateTime paidAt;
    private LocalDateTime canceledAt;
    private String cancelReason;
    /*
    * salesOrderId of the correction invoice, if this invoice has been cancelled and a correction invoice has been created.
    * */
    @Column(name = "correction_sales_order_id")
    private UUID correctionSalesOrderId;
    @Embedded
    private InvoiceCorrection correction;
    @Embedded
    private ExternalInvoiceRecipient externalRecipient;
    private LocalDateTime paymentReminderSentAt;
    private LocalDate paymentDueOn;
    private boolean sendPaymentReminder;
    @Version
    private long version; // entity version for optimistic locking

    @Generated(event = EventType.INSERT)
    @Column(name = "sequence_number", insertable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private long sequenceNumber;

    @OneToMany(mappedBy = "invoice", cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE})
    private List<InvoiceItem> invoiceItems = new ArrayList<>();

    public static Invoice createNewForApplication(
            final String businessPartnerId,
            final List<InvoiceItem> invoiceItems,
            final int paymentDueDays,
            final boolean sendPaymentReminder) {
        final var creationDate = LocalDateTime.now();
        return createNewForApplication(
                businessPartnerId,
                invoiceItems,
                creationDate.toLocalDate().plusDays(paymentDueDays),
                sendPaymentReminder,
                creationDate);
    }

    public static Invoice createNewForApplication(
            final String businessPartnerId,
            final List<InvoiceItem> invoiceItems,
            final LocalDate paymentDueOn,
            final boolean sendPaymentReminder) {
        final var creationDate = LocalDateTime.now();
        return createNewForApplication(businessPartnerId, invoiceItems, paymentDueOn, sendPaymentReminder, creationDate);
    }

    private static Invoice createNewForApplication(
            final String businessPartnerId,
            final List<InvoiceItem> invoiceItems,
            final LocalDate paymentDueOn,
            final boolean sendPaymentReminder,
            final LocalDateTime creationDate) {
        final var bazgControlOffice = ControlOffice.BAZG;
        final var businessId = BusinessIdGenerator.generateBusinessId(true, bazgControlOffice.getCode(), creationDate);
        return new Invoice(
                null, businessId,
                InvoiceStatus.REQUESTED, BillableKind.APPLICATION,
                creationDate, bazgControlOffice,
                businessPartnerId, null,
                null, null, null,
                PaymentTracking.KNOWN,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                paymentDueOn,
                sendPaymentReminder,
                1,
                0, invoiceItems
        );
    }

    public static Invoice createNewForRegistration(
            final String businessPartnerId,
            final List<InvoiceItem> invoiceItems,
            final int paymentDueDays) {
        final var creationDate = LocalDateTime.now();
        return createNewForRegistration(
                businessPartnerId,
                invoiceItems,
                creationDate.toLocalDate().plusDays(paymentDueDays),
                creationDate);
    }

    public static Invoice createNewForRegistration(
            final String businessPartnerId,
            final List<InvoiceItem> invoiceItems,
            final LocalDate paymentDueOn) {
        final var creationDate = LocalDateTime.now();
        return createNewForRegistration(businessPartnerId, invoiceItems, paymentDueOn, creationDate);
    }

    private static Invoice createNewForRegistration(
            final String businessPartnerId,
            final List<InvoiceItem> invoiceItems,
            final LocalDate paymentDueOn,
            final LocalDateTime creationDate) {
        final var bazgControlOffice = ControlOffice.BAZG;
        final var businessId = BusinessIdGenerator.generateBusinessId(true, bazgControlOffice.getCode(), creationDate);
        return new Invoice(
                null, businessId,
                InvoiceStatus.REQUESTED, BillableKind.REGISTRATION,
                creationDate, bazgControlOffice,
                businessPartnerId, null,
                null, null, null,
                PaymentTracking.KNOWN,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                paymentDueOn,
                false,
                1,
                0, invoiceItems
        );
    }

    public static Invoice createNewForManual(
            final InvoiceRecipient recipient,
            final List<InvoiceItem> invoiceItems,
            final ControlOffice office) {
        final var externalRecipient = recipient instanceof ExternalInvoiceRecipient external ? external : null;
        return createNewManualInvoice(recipient.getId(), externalRecipient, invoiceItems, office);
    }

    public static Invoice createNewForManual(
            final String businessPartnerId,
            final List<InvoiceItem> invoiceItems,
            final ControlOffice office) {
        return createNewManualInvoice(businessPartnerId, null, invoiceItems, office);
    }

    private static Invoice createNewManualInvoice(
            final String businessPartnerId,
            final ExternalInvoiceRecipient externalRecipient,
            final List<InvoiceItem> invoiceItems,
            final ControlOffice office) {
        final var creationDate = LocalDateTime.now();
        final var businessId = BusinessIdGenerator.generateBusinessId(true, office.getCode(), creationDate);
        final var paymentDueOn = creationDate.toLocalDate().plusDays(30);
        return new Invoice(
                null, businessId,
                InvoiceStatus.REQUESTED, BillableKind.MANUAL,
                creationDate, office,
                businessPartnerId, null,
                null, null, null,
                PaymentTracking.KNOWN,
                null,
                null,
                null,
                null,
                null,
                null,
                externalRecipient,
                null,
                paymentDueOn,
                false,
                1,
                0, invoiceItems
        );
    }

    public static Invoice createNewForOrder(
            final boolean single,
            final String businessPartnerId, final String intermediaryBusinessPartnerId,
            final ControlOffice office, final List<InvoiceItem> invoiceItems) {
        final var creationDate = LocalDateTime.now();
        final var businessId = BusinessIdGenerator.generateBusinessId(single, office.getCode(), creationDate);
        return new Invoice(
                null, businessId,
                InvoiceStatus.REQUESTED, BillableKind.ORDER,
                creationDate, office,
                businessPartnerId, intermediaryBusinessPartnerId,
                null, null, null,
                PaymentTracking.KNOWN,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                1,
                0, invoiceItems
        );
    }

    public void recordSalesOrderCreated(final String sapSalesOrderId) {
        this.sapSalesOrderId = sapSalesOrderId;
        transitionToStatusIfAllowed(SALES_ORDER_CREATED);
        this.salesOrderCreatedAt = LocalDateTime.now();
    }

    public void recordSalesOrderRejected() {
        transitionToStatusIfAllowed(InvoiceStatus.REJECTED);
    }

    public boolean isRejected() {
        return this.status == InvoiceStatus.REJECTED;
    }

    public boolean hasRequestedCorrection() {
        return hasCorrection() && this.correction.getStatus() == InvoiceCorrectionStatus.REQUESTED;
    }

    public boolean hasExternalRecipient() {
        return externalRecipient != null;
    }

    public InvoiceRecipient getRecipient(final Function<String, BusinessPartner> businessPartnerLookup) {
        if (hasExternalRecipient()) {
            return externalRecipient;
        }
        return businessPartnerLookup.apply(businessPartnerId);
    }

    public String getSalesDocumentId() {
        return sapSalesOrderId;
    }

    public UUID getCorrectionSalesOrderId() {
        if (hasCorrection() && correction.getSalesOrderRequestId() != null) {
            return correction.getSalesOrderRequestId();
        }
        return correctionSalesOrderId;
    }

    public void recordInvoiceUploaded(final String preziusInputFileId) {
        this.externalInvoiceDocumentId = preziusInputFileId;
        transitionToStatusIfAllowed(SALES_ORDER_CREATED);
        this.salesOrderCreatedAt = LocalDateTime.now();
    }

    public void correct(final PositionCorrectionSnapshot snapshot) {
        if (this.status == InvoiceStatus.REQUESTED) {
            throw new CannotCorrectPendingSalesOrderException(this.businessId, "Invoice is still in status REQUESTED");
        }
        if (this.status == InvoiceStatus.REJECTED) {
            throw new CannotCorrectPendingSalesOrderException(this.businessId, "Invoice sales order was rejected and no sales order exists to correct");
        }
        if (hasCorrection() && (this.correction.getStatus() == InvoiceCorrectionStatus.REQUESTED
                || this.correction.getStatus() == InvoiceCorrectionStatus.REJECTED)) {
            throw new CannotCorrectPendingSalesOrderException(this.businessId, "Previous correction is in status " + this.correction.getStatus());
        }
        if (this.status == InvoiceStatus.CANCELED) {
            throw new CannotCorrectCanceledInvoiceException(this.businessId, "Invoice is already canceled");
        }

        final String referencedSapSalesOrderId = hasCorrection() && this.correction.getSapSalesOrderId() != null
                ? this.correction.getSapSalesOrderId()
                : this.sapSalesOrderId;

        this.correction = InvoiceCorrection.createNew(office, referencedSapSalesOrderId, snapshot);
        this.correctionSalesOrderId = this.correction.getSalesOrderRequestId();
    }

    public void cancel(final String reason) {
        if (!isRejected()) {
            correct(buildCancellationSnapshot());
        }
        transitionToStatusIfAllowed(InvoiceStatus.CANCELED);
        this.canceledAt = LocalDateTime.now();
        this.cancelReason = reason;
    }

    public void recordCorrectionSalesOrderCreated(final String sapSalesOrderId) {
        if (hasCorrection()) {
            this.correction.recordSalesOrderCreated(sapSalesOrderId);
        }
    }

    public void recordCorrectionSalesOrderRejected() {
        if (hasCorrection()) {
            this.correction.recordSalesOrderRejected();
        }
    }

    public boolean isCorrectionOrCanceled() {
        return hasCorrection() || this.status == InvoiceStatus.CANCELED;
    }

    public void retryCorrectionSalesOrder() {
        if (!hasCorrection()) {
            throw new ResendNotAllowedException(this.businessId, "invoice is canceled without a correction, nothing to resend");
        }
        if (!this.correction.hasResendableData()) {
            throw new ResendNotAllowedException(this.businessId,
                    "the cancellation predates correction business ids and position snapshots");
        }
        if (this.correction.getStatus() != InvoiceCorrectionStatus.REJECTED) {
            throw new ResendNotAllowedException(this.businessId,
                    "correction is in status %s, only REJECTED corrections can be resent".formatted(this.correction.getStatus()));
        }
        this.correction.markRetryRequested();
    }

    public void retrySalesOrder() {
        if (this.status != InvoiceStatus.REJECTED) {
            throw new ResendNotAllowedException(this.businessId,
                    "invoice is in status %s, only REJECTED invoices can be resent".formatted(this.status));
        }
        transitionToStatusIfAllowed(InvoiceStatus.REQUESTED);
    }

    public void recordCorrectionExternalInvoiceId(final String externalInvoiceId) {
        if (hasCorrection()) {
            this.correction.recordExternalInvoiceId(externalInvoiceId);
        }
    }

    private PositionCorrectionSnapshot buildCancellationSnapshot() {
        final List<UpdatedPosition> updatedPositions = new ArrayList<>();
        for (final Billing billing : getBillingsOrEmpty()) {
            updatedPositions.addAll(billing.toCancellationPositions());
        }
        return new PositionCorrectionSnapshot(updatedPositions);
    }

    public boolean hasCorrection() {
        return this.correction != null && this.correction.hasCorrection();
    }

    public void markAsPaid(final LocalDateTime paidAt) {
        transitionToStatusIfAllowed(InvoiceStatus.PAID);
        this.paidAt = paidAt;
        this.paymentTracking = PaymentTracking.KNOWN;
    }

    public void updateExternalInvoiceId(final String externalInvoiceId) {
        this.externalInvoiceId = externalInvoiceId;
    }

    public void updateExternalInvoiceDocumentId(final String externalInvoiceDocumentId) {
        this.externalInvoiceDocumentId = externalInvoiceDocumentId;
    }

    public void recordPaymentReminderSent() {
        this.paymentReminderSentAt = LocalDateTime.now();
    }

    @Transient
    public Tenant getTenant() {
        return Optional.of(office)
                       .map(ControlOffice::getTenant)
                       .orElse(null);
    }

    public BigDecimal getTotalCostsWithVat() {
        return this.getBillingsOrEmpty().stream()
                .map(Billing::getTotalCostWithVat)
                   .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalCostsNoVat() {
        return this.getBillingsOrEmpty().stream()
                   .map(Billing::getTotalCostNoVat)
                   .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalShippingCosts() {
        return this.getBillingsOrEmpty().stream()
                   .map(Billing::getShippingCosts)
                   .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalPackingCosts() {
        return this.getBillingsOrEmpty().stream()
                   .map(Billing::getPackingCosts)
                   .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalTypeSpecificCostsByType(final Billing.BillingType billingType) {
        return this.getBillingsOrEmpty().stream()
                   .filter(billing -> billing.getBillingType() == billingType)
                   .map(Billing::getTypeSpecificCosts)
                   .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<Billing> getBillingsOrEmpty() {
        return Optional.ofNullable(invoiceItems).orElse(List.of())
                .stream()
                .map(InvoiceItem::getBilling)
                .filter(Objects::nonNull)
                .toList();
    }

    public List<ManualBillingPosition> getManualBillingPositionsByFeeRubric(final FeeRubric feeRubric) {
        return getBillingsOrEmpty().stream()
                .filter(ManualBilling.class::isInstance)
                .map(ManualBilling.class::cast)
                .flatMap(manualBilling -> manualBilling.getManualBillingPositions().stream())
                .filter(position -> position.getFeeRubric() == feeRubric)
                .toList();
    }

    public List<ManualBillingPosition> getManualBillingPositions() {
        return getBillingsOrEmpty().stream()
                .filter(ManualBilling.class::isInstance)
                .map(ManualBilling.class::cast)
                .flatMap(manualBilling -> manualBilling.getManualBillingPositions().stream())
                .toList();
    }

    public Optional<ManualBilling> getManualBilling() {
        return getBillingsOrEmpty().stream()
                .filter(ManualBilling.class::isInstance)
                .map(ManualBilling.class::cast)
                .findFirst();
    }

    private void transitionToStatusIfAllowed(final InvoiceStatus targetStatus) {
        if (!status.canTransitionToStatus(targetStatus)) {
            throw new InvoiceStatusTransitionNotAllowedException(id, status, targetStatus);
        }
        this.status = targetStatus;
    }

    public enum PaymentTracking {
        KNOWN,
        UNKNOWN
    }
}
