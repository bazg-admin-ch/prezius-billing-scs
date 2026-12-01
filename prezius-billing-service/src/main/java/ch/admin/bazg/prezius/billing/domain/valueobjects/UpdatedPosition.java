package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;

import java.io.Serializable;
import java.math.BigDecimal;

public record UpdatedPosition(
        FeeRubric feeRubric,
        BigDecimal previousAmountWithVat,
        BigDecimal newAmountWithVat
) implements Serializable {}
