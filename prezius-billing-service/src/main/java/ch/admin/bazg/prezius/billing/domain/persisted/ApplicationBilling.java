package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Getter
@Entity
@DiscriminatorValue("APPLICATION")
public class ApplicationBilling extends Billing {

    private RegistrationDetailType registrationDetailType;
    private BigDecimal registrationCosts;
    @Enumerated(EnumType.STRING)
    private FeeRubric registrationFeeRubric;

    protected ApplicationBilling() {
        super.billingType = BillingType.APPLICATION;
    }

    public static ApplicationBilling createNew(
            final RegistrationDetailType registrationDetailType,
            final BigDecimal registrationCosts,
            final FeeRubric registrationFeeRubric,
            final BigDecimal totalCostNoVat,
            final BigDecimal totalCostWithVat,
            final Vat vat) {
        final var applicationBilling = new ApplicationBilling();
        applicationBilling.registrationDetailType = registrationDetailType;
        applicationBilling.registrationCosts = registrationCosts;
        applicationBilling.registrationFeeRubric = registrationFeeRubric;
        applicationBilling.shippingCosts = BigDecimal.ZERO;
        applicationBilling.packingCosts = BigDecimal.ZERO;
        applicationBilling.totalCostNoVat = totalCostNoVat;
        applicationBilling.totalCostWithVat = totalCostWithVat;
        applicationBilling.vat = vat;
        return applicationBilling;
    }

    public List<BillingPosition> getBillingPositions() {
        return List.of();
    }

    @Override
    public List<ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition> toCancellationPositions() {
        if (registrationFeeRubric != null && totalCostWithVat != null) {
            return List.of(new ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition(
                    registrationFeeRubric, totalCostWithVat, BigDecimal.ZERO));
        }
        return List.of();
    }

    @Builder(toBuilder = true)
    @SuppressWarnings("unused")
    /* only used for creating a builder, that includes all child and parent fields. Lombok does not offer an automatic way for this
      Builder used in OrderGenerator because we do not want to expose unnecessary setters.
      Let Intellij generate new constructors when fields change
    * */

    public ApplicationBilling(final UUID id, final BillingType billingType, final InvoiceItem invoiceItem, final BigDecimal shippingCosts,
                              final BigDecimal packingCosts, final BigDecimal totalCostNoVat,
                              final BigDecimal totalCostWithVat, final Vat vat, final RegistrationDetailType registrationDetailType, final BigDecimal registrationCosts,
                              final FeeRubric registrationFeeRubric) {
        super(id, billingType, invoiceItem, shippingCosts, packingCosts, totalCostNoVat, totalCostWithVat, vat);
        this.registrationDetailType = registrationDetailType;
        this.registrationCosts = registrationCosts;
        this.registrationFeeRubric = registrationFeeRubric;
    }
}
