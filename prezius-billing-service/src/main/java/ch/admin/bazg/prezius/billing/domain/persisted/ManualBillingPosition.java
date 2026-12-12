package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Entity
@Table(name = "manual_billing_position")
@Getter
public class ManualBillingPosition implements BillingPosition {

    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.UUID)
    protected UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_rubric")
    protected FeeRubric feeRubric;

    @Column(name = "POSITION_NUMBER")
    private int positionNumber;

    @Column(name = "cost_no_vat")
    protected BigDecimal costNoVat;

    @Column(name = "cost_with_vat")
    protected BigDecimal costWithVat;

    @Embedded
    protected Vat vat;

    @ManyToOne
    @JoinColumn(name = "BILLING_ID")
    protected ManualBilling billing;

    public static ManualBillingPosition createNew(
            final int positionNumber,
            final FeeRubric feeRubric,
            final BigDecimal costNoVat) {
        return createNew(positionNumber, feeRubric, costNoVat, costNoVat, Vat.zeroVat());
    }

    public static ManualBillingPosition createNew(
            final int positionNumber,
            final FeeRubric feeRubric,
            final BigDecimal costNoVat,
            final BigDecimal costWithVat,
            final Vat vat) {
        return new ManualBillingPosition(
                null, feeRubric, positionNumber,
                costNoVat, costWithVat, vat, null
        );
    }

    @Override
    public UUID getPositionId() {
        return null;
    }

    @Override
    public BigDecimal getPrice() {
        return costNoVat;
    }

    @Override
    public void updateBilling(final Billing billing) {
        this.billing = (ManualBilling) billing;
    }

    public void updateCost(final BigDecimal costNoVat, final BigDecimal costWithVat, final Vat vat) {
        this.costNoVat = costNoVat;
        this.costWithVat = costWithVat;
        this.vat = vat;
    }
}
