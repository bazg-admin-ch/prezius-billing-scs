package ch.admin.bazg.prezius.billing.domain.persisted;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;

@ToString
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
public class Vat {

    @Column(name = "VAT_SUBJECT_AMOUNT")
    private BigDecimal vatSubjectAmount;

    @Column(name = "VAT_PERCENT")
    private BigDecimal vatPercent;

    @Column(name = "VAT_AMOUNT")
    private BigDecimal vatAmount;

    public static Vat zeroVat() {
        return new Vat(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public static Vat zeroVatWithPercent(final BigDecimal vatPercent) {
        return new Vat(BigDecimal.ZERO, vatPercent, BigDecimal.ZERO);
    }

    public static final BigDecimal STANDARD_VAT = new BigDecimal("8.10");
}
