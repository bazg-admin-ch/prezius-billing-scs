package ch.admin.bazg.prezius.billing.domain.valueobjects;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.stream.Stream;

@Builder(toBuilder = true)
public record AdditionalHallmarkingBillingCosts(
        BigDecimal acceptanceCosts,
        BigDecimal shippingCosts,
        BigDecimal onSiteControlHallmarkingCosts,
        BigDecimal onSiteTransferCosts,
        BigDecimal transferCosts,
        BigDecimal packingCosts,
        BigDecimal complaintControlCosts,
        BigDecimal additionalContractCosts,
        BigDecimal totalWithVat
) {
}
