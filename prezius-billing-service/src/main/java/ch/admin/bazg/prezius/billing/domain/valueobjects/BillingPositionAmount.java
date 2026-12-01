package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;

import java.math.BigDecimal;

public record BillingPositionAmount(FeeRubric feeRubric, BigDecimal amountWithVat) {}
