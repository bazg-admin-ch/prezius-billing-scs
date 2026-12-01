package ch.admin.bazg.prezius.billing.domain.domainservice.registrationbilling;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.exception.CostCalculationNotImplementedForTypeException;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class RegistrationBillingCalculationService {

    private static final BigDecimal PURCHASE_REGISTRATION_SURVEILLANCE_COSTS = BigDecimal.valueOf(2000);
    private static final BigDecimal MELTERS_LICENCE_SURVEILLANCE_COSTS = BigDecimal.valueOf(1000);
    private static final BigDecimal ASSAYER_LICENCE_SURVEILLANCE_COSTS = BigDecimal.valueOf(5000);
    private static final BigDecimal ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING_SURVEILLANCE_COSTS = BigDecimal.valueOf(5000);
    private static final int MONTHS_PER_YEAR = 12;

    public static RegistrationBilling calculate(final RegistrationDetailType registrationDetailType, final LocalDate registeredOn) {
        if (registrationDetailType == LicenceType.PURCHASE_REGISTRATION) {
            return createFlatFeeBilling(registrationDetailType, PURCHASE_REGISTRATION_SURVEILLANCE_COSTS, FeeRubric.PURCHASE_MELTING_GOODS);
        }
        if (registrationDetailType == LicenceType.MELTERS_LICENCE) {
            return createFlatFeeBilling(registrationDetailType, MELTERS_LICENCE_SURVEILLANCE_COSTS, FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);
        }
        if (registrationDetailType == LicenceType.ASSAYER_LICENCE) {
            return createFlatFeeBilling(registrationDetailType, ASSAYER_LICENCE_SURVEILLANCE_COSTS, FeeRubric.PROFESSIONAL_LICENSE_TRADER);
        }
        if (registrationDetailType == LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING) {
            final var surveillanceCosts = calculateProRatedSurveillanceCosts(registeredOn);
            return createFlatFeeBilling(registrationDetailType, surveillanceCosts, FeeRubric.BANK_TRADE_FEES);
        }

        throw new CostCalculationNotImplementedForTypeException(registrationDetailType);
    }

    private static BigDecimal calculateProRatedSurveillanceCosts(final LocalDate registeredOn) {
        final int previousYear = LocalDate.now().getYear() - 1;
        if (registeredOn.getYear() < previousYear) {
            return ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING_SURVEILLANCE_COSTS;
        }

        final int activeMonths = MONTHS_PER_YEAR - registeredOn.getMonthValue() + 1;
        return ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING_SURVEILLANCE_COSTS
                .multiply(BigDecimal.valueOf(activeMonths))
                .divide(BigDecimal.valueOf(MONTHS_PER_YEAR), 2, RoundingMode.HALF_UP);
    }

    private static RegistrationBilling createFlatFeeBilling(final RegistrationDetailType registrationDetailType,
                                                              final BigDecimal surveillanceCosts,
                                                              final FeeRubric surveillanceFeeRubric) {
        return RegistrationBilling.createNew(
                registrationDetailType,
                surveillanceCosts,
                surveillanceFeeRubric,
                surveillanceCosts,
                surveillanceCosts,
                Vat.zeroVat());
    }
}

