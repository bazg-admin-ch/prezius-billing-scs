package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.domain.persisted.BillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Entity
@Table(name = "billing")
@ToString
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "BILLING_TYPE", discriminatorType = DiscriminatorType.STRING)
public abstract class Billing {

    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.UUID)
    protected UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_type", nullable = false, insertable = false, updatable = false)
    protected BillingType billingType;

    @OneToOne
    @JoinColumn(name = "INVOICE_ITEM_ID", referencedColumnName = "ID")
    protected InvoiceItem invoiceItem;

    @Column(name = "shipping_fee")
    protected BigDecimal shippingCosts;

    @Column(name = "packing_fee")
    protected BigDecimal packingCosts;

    protected BigDecimal totalCostNoVat;

    protected BigDecimal totalCostWithVat;

    @Embedded
    protected Vat vat;

    public abstract List<BillingPosition> getBillingPositions();

    public abstract List<ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition> toCancellationPositions();

    public void updateInvoiceItem(final InvoiceItem invoiceItem) {
        this.invoiceItem = invoiceItem;
    }

    public BigDecimal getTypeSpecificCosts() {
        return totalCostNoVat
                .subtract(packingCosts)
                .subtract(shippingCosts);
    }

    @RequiredArgsConstructor
    @Getter
    public enum BillingType {
        HALLMARKING_ORDER(BillableKind.ORDER),
        ANALYSIS_ORDER(BillableKind.ORDER),
        APPLICATION(BillableKind.APPLICATION),
        REGISTRATION(BillableKind.REGISTRATION),
        MANUAL(BillableKind.MANUAL);

        private final BillableKind billableKind;

        public static List<BillingType> findAllByBillableKind(final BillableKind billableKind) {
            return Stream.of(values())
                    .filter(type -> type.getBillableKind().equals(billableKind))
                    .toList();
        }
    }
}
