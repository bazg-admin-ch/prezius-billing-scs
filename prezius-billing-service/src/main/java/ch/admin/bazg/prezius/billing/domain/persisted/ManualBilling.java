package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import jakarta.persistence.CascadeType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import lombok.Builder;
import lombok.Getter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Entity
@DiscriminatorValue("MANUAL")
public class ManualBilling extends Billing {

    @OneToMany(mappedBy = "billing", cascade = CascadeType.ALL)
    @BatchSize(size = 50)
    protected List<ManualBillingPosition> manualBillingPositions;

    protected ManualBilling() {
        super.billingType = BillingType.MANUAL;
    }

    public static ManualBilling createNew(
            final List<ManualBillingPosition> billingPositions,
            final BigDecimal totalCostNoVat,
            final BigDecimal totalCostWithVat,
            final Vat vat) {

        final var manualBilling = new ManualBilling();
        manualBilling.manualBillingPositions = billingPositions;
        manualBilling.billingType = BillingType.MANUAL;
        manualBilling.totalCostNoVat = totalCostNoVat;
        manualBilling.totalCostWithVat = totalCostWithVat;
        manualBilling.vat = vat;
        return manualBilling;
    }

    @Builder(toBuilder = true)
    @SuppressWarnings("unused")
    /* only used for creating a builder, that includes all child and parent fields. Lombok does not offer an automatic way for this
      Builder used in OrderGenerator because we do not want to expose unnecessary setters.
      Let Intellij generate new constructors when fields change
    * */
    public ManualBilling(final List<ManualBillingPosition> manualBillingPositions) {
        this.manualBillingPositions = manualBillingPositions;
    }

    @Override
    public List<BillingPosition> getBillingPositions() {
        return manualBillingPositions.stream()
                                .map(BillingPosition.class::cast)
                                .toList();
    }

    @Override
    public List<ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition> toCancellationPositions() {
        if (manualBillingPositions == null) {
            return List.of();
        }
        return manualBillingPositions.stream()
                .map(position -> new ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition(
                        position.getFeeRubric(), position.getCostWithVat(), BigDecimal.ZERO))
                .toList();
    }

}
