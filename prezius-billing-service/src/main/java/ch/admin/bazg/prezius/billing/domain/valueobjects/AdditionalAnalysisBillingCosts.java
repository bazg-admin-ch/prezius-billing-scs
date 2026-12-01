package ch.admin.bazg.prezius.billing.domain.valueobjects;

import lombok.Builder;

import java.math.BigDecimal;

@Builder(toBuilder = true)
public record AdditionalAnalysisBillingCosts(
        BigDecimal shippingCosts,
        BigDecimal packingCosts
) {
}
