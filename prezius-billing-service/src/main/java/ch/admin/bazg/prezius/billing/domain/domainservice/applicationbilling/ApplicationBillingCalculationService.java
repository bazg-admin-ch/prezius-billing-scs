package ch.admin.bazg.prezius.billing.domain.domainservice.applicationbilling;

import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.exception.CostCalculationNotImplementedForCombinationException;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ApplicationBillingCalculationService {

    private record BillingKey(RegistrationDetailType registrationDetailType, ApplicationType applicationType) {}
    private record BillingConfiguration(BigDecimal registrationCosts, FeeRubric registrationFeeRubric) {}

    private static final Map<BillingKey, BillingConfiguration> BILLING_CONFIGURATIONS = Map.ofEntries(
            Map.entry(new BillingKey(MarkType.RESPONSIBILITY_MARK, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(800), FeeRubric.REGISTRATION_RENEWAL_MARK)),
            Map.entry(new BillingKey(MarkType.RESPONSIBILITY_MARK, ApplicationType.RENEWAL),
                      new BillingConfiguration(BigDecimal.valueOf(800), FeeRubric.REGISTRATION_RENEWAL_MARK)),
            Map.entry(new BillingKey(MarkType.INDIVIDUAL_MELTERS_MARK, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(200), FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)),
            Map.entry(new BillingKey(LicenceType.INDIVIDUAL_MELTERS_LICENCE, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(200), FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)),
            Map.entry(new BillingKey(LicenceType.PURCHASE_REGISTRATION, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(2000), FeeRubric.PURCHASE_MELTING_GOODS)),
            Map.entry(new BillingKey(LicenceType.MELTERS_LICENCE, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(1000), FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)),
            Map.entry(new BillingKey(MarkType.MELTERS_MARK, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(200), FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)),
            Map.entry(new BillingKey(LicenceType.ASSAYER_LICENCE, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(1500), FeeRubric.PROFESSIONAL_LICENSE_TRADER)),
            Map.entry(new BillingKey(MarkType.ASSAYERS_MARK, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(200), FeeRubric.PROFESSIONAL_LICENSE_TRADER)),
            Map.entry(new BillingKey(LicenceType.MELTERS_LICENCE, ApplicationType.RENEWAL),
                      new BillingConfiguration(BigDecimal.valueOf(1000), FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)),
            Map.entry(new BillingKey(LicenceType.PURCHASE_LICENCE, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(2500), FeeRubric.PURCHASE_MELTING_GOODS)),
            Map.entry(new BillingKey(LicenceType.PURCHASE_LICENCE, ApplicationType.RENEWAL),
                      new BillingConfiguration(BigDecimal.valueOf(2500), FeeRubric.PURCHASE_MELTING_GOODS)),
            Map.entry(new BillingKey(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(2500), FeeRubric.BANK_TRADE_FEES)),
            Map.entry(new BillingKey(LicenceType.INDIVIDUAL_MELTERS_LICENCE, ApplicationType.RENEWAL),
                      new BillingConfiguration(BigDecimal.valueOf(200), FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)),
            Map.entry(new BillingKey(MarkType.COLLECTIVE_RESPONSIBILITY_MARK, ApplicationType.NEW_REGISTRATION),
                      new BillingConfiguration(BigDecimal.valueOf(800), FeeRubric.REGISTRATION_RENEWAL_MARK)),
            Map.entry(new BillingKey(MarkType.COLLECTIVE_RESPONSIBILITY_MARK, ApplicationType.RENEWAL),
                      new BillingConfiguration(BigDecimal.valueOf(800), FeeRubric.REGISTRATION_RENEWAL_MARK))
    );

    public static ApplicationBilling calculate(final RegistrationDetailType registrationDetailType, final ApplicationType applicationType) {
        final var billingConfiguration = BILLING_CONFIGURATIONS.get(new BillingKey(registrationDetailType, applicationType));
        if (billingConfiguration == null) {
            throw new CostCalculationNotImplementedForCombinationException(registrationDetailType, applicationType);
        }

        return ApplicationBilling.createNew(
                registrationDetailType,
                billingConfiguration.registrationCosts(),
                billingConfiguration.registrationFeeRubric(),
                billingConfiguration.registrationCosts(),
                billingConfiguration.registrationCosts(),
                Vat.zeroVat());
    }
}
