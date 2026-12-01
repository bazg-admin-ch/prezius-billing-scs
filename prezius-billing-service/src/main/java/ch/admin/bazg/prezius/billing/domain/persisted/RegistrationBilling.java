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
@DiscriminatorValue("REGISTRATION")
public class RegistrationBilling extends Billing {

    private RegistrationDetailType registrationDetailType;
    private BigDecimal surveillanceCosts;
    @Enumerated(EnumType.STRING)
    private FeeRubric surveillanceFeeRubric;

    protected RegistrationBilling() {
        super.billingType = BillingType.REGISTRATION;
    }

    public static RegistrationBilling createNew(
            final RegistrationDetailType registrationDetailType,
            final BigDecimal surveillanceCosts,
            final FeeRubric surveillanceFeeRubric,
            final BigDecimal totalCostNoVat,
            final BigDecimal totalCostWithVat,
            final Vat vat) {
        final var registrationBilling = new RegistrationBilling();
        registrationBilling.registrationDetailType = registrationDetailType;
        registrationBilling.surveillanceCosts = surveillanceCosts;
        registrationBilling.surveillanceFeeRubric = surveillanceFeeRubric;
        registrationBilling.shippingCosts = BigDecimal.ZERO;
        registrationBilling.packingCosts = BigDecimal.ZERO;
        registrationBilling.totalCostNoVat = totalCostNoVat;
        registrationBilling.totalCostWithVat = totalCostWithVat;
        registrationBilling.vat = vat;
        return registrationBilling;
    }

    public List<BillingPosition> getBillingPositions() {
        return List.of();
    }

    @Override
    public List<ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition> toCancellationPositions() {
        if (surveillanceFeeRubric != null && totalCostWithVat != null) {
            return List.of(new ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition(
                    surveillanceFeeRubric, totalCostWithVat, BigDecimal.ZERO));
        }
        return List.of();
    }

    @Builder(toBuilder = true)
    @SuppressWarnings("unused")
    public RegistrationBilling(final UUID id, final BillingType billingType, final InvoiceItem invoiceItem, final BigDecimal shippingCosts,
                               final BigDecimal packingCosts, final BigDecimal totalCostNoVat,
                               final BigDecimal totalCostWithVat, final Vat vat, final RegistrationDetailType registrationDetailType,
                               final BigDecimal surveillanceCosts, final FeeRubric surveillanceFeeRubric) {
        super(id, billingType, invoiceItem, shippingCosts, packingCosts, totalCostNoVat, totalCostWithVat, vat);
        this.registrationDetailType = registrationDetailType;
        this.surveillanceCosts = surveillanceCosts;
        this.surveillanceFeeRubric = surveillanceFeeRubric;
    }
}
