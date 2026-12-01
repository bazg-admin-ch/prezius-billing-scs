package ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling;

import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.domainservice.applicationbilling.ApplicationBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.exception.CostCalculationNotImplementedForCombinationException;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationBillingCalculationServiceTest {

    @ParameterizedTest
    @CsvSource({
            "RESPONSIBILITY_MARK, NEW_REGISTRATION, 800",
            "RESPONSIBILITY_MARK, RENEWAL,          800",
            "INDIVIDUAL_MELTERS_MARK, NEW_REGISTRATION, 200"
    })
    void calculateWithDifferentMarkTypesAndApplicationTypes(final MarkType markType, final ApplicationType applicationType, final BigDecimal expectedRegistrationCosts) {
        final var calculatedBilling = ApplicationBillingCalculationService.calculate(markType, applicationType);

        this.assertBilling(calculatedBilling, markType, expectedRegistrationCosts);
    }

    @ParameterizedTest
    @CsvSource({
            "MELTERS_MARK, NEW_REGISTRATION, 200, REGISTRATION_RENEWAL_MELTERS_LICENCE",
            "ASSAYERS_MARK, NEW_REGISTRATION, 200, PROFESSIONAL_LICENSE_TRADER",
            "COLLECTIVE_RESPONSIBILITY_MARK, NEW_REGISTRATION, 800, REGISTRATION_RENEWAL_MARK",
            "COLLECTIVE_RESPONSIBILITY_MARK, RENEWAL, 800, REGISTRATION_RENEWAL_MARK"
    })
    void calculateWithNewMarkTypes(final MarkType markType, final ApplicationType applicationType, final BigDecimal expectedRegistrationCosts,
                                   final FeeRubric expectedRegistrationFeeRubric) {
        final var calculatedBilling = ApplicationBillingCalculationService.calculate(markType, applicationType);

        this.assertBilling(calculatedBilling, markType, expectedRegistrationCosts);
        assertThat(calculatedBilling.getRegistrationFeeRubric()).isEqualTo(expectedRegistrationFeeRubric);
    }

    @ParameterizedTest
    @CsvSource({
            "INDIVIDUAL_MELTERS_LICENCE, NEW_REGISTRATION, 200, REGISTRATION_RENEWAL_MELTERS_LICENCE",
            "INDIVIDUAL_MELTERS_LICENCE, RENEWAL, 200, REGISTRATION_RENEWAL_MELTERS_LICENCE",
            "PURCHASE_REGISTRATION, NEW_REGISTRATION, 2000, PURCHASE_MELTING_GOODS",
            "MELTERS_LICENCE, NEW_REGISTRATION, 1000, REGISTRATION_RENEWAL_MELTERS_LICENCE",
            "ASSAYER_LICENCE, NEW_REGISTRATION, 1500, PROFESSIONAL_LICENSE_TRADER",
            "MELTERS_LICENCE, RENEWAL, 1000, REGISTRATION_RENEWAL_MELTERS_LICENCE",
            "PURCHASE_LICENCE, NEW_REGISTRATION, 2500, PURCHASE_MELTING_GOODS",
            "PURCHASE_LICENCE, RENEWAL, 2500, PURCHASE_MELTING_GOODS",
            "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, NEW_REGISTRATION, 2500, BANK_TRADE_FEES"
    })
    void calculateWithDifferentLicenceTypes(final LicenceType licenceType, final ApplicationType applicationType, final BigDecimal expectedRegistrationCosts,
                                            final FeeRubric expectedRegistrationFeeRubric) {
        final var calculatedBilling = ApplicationBillingCalculationService.calculate(licenceType, applicationType);

        this.assertBilling(calculatedBilling, licenceType, expectedRegistrationCosts);
        assertThat(calculatedBilling.getRegistrationFeeRubric()).isEqualTo(expectedRegistrationFeeRubric);
    }

    @ParameterizedTest(name = "{0} + {1}")
    @CsvSource({
            "INDIVIDUAL_MELTERS_MARK, RENEWAL",
            "INDIVIDUAL_MELTERS_MARK, DELETION",
            "RESPONSIBILITY_MARK, DELETION",
    })
    void whenUnsupportedMarkCombination_thenThrowExceptionWithBothTypes(final MarkType markType, final ApplicationType applicationType) {
        assertThatThrownBy(() -> ApplicationBillingCalculationService.calculate(markType, applicationType))
                .isInstanceOf(CostCalculationNotImplementedForCombinationException.class)
                .hasMessageContaining(applicationType.name());
    }

    @ParameterizedTest(name = "{0} + {1}")
    @CsvSource({
            "INDIVIDUAL_MELTERS_LICENCE, DELETION",
            "PURCHASE_REGISTRATION, RENEWAL",
            "PURCHASE_REGISTRATION, DELETION",
            "PURCHASE_LICENCE, DELETION",
            "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, RENEWAL",
            "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, DELETION",
    })
    void whenUnsupportedLicenceCombination_thenThrowExceptionWithBothTypes(final LicenceType licenceType, final ApplicationType applicationType) {
        assertThatThrownBy(() -> ApplicationBillingCalculationService.calculate(licenceType, applicationType))
                .isInstanceOf(CostCalculationNotImplementedForCombinationException.class)
                .hasMessageContaining(applicationType.name());
    }

    @ParameterizedTest(name = "{0} + {1}")
    @CsvSource({
            "AGREEMENT_TYPE_ONE, NEW_REGISTRATION",
            "AGREEMENT_TYPE_ONE, RENEWAL",
            "AGREEMENT_TYPE_TWO, RENEWAL",
    })
    void whenAgreementTypeCombination_thenThrowException(final AgreementType agreementType, final ApplicationType applicationType) {
        assertThatThrownBy(() -> ApplicationBillingCalculationService.calculate(agreementType, applicationType))
                .isInstanceOf(CostCalculationNotImplementedForCombinationException.class)
                .hasMessageContaining(applicationType.name());
    }

    private void assertBilling(final ApplicationBilling applicationBilling, final RegistrationDetailType registrationDetailType, final BigDecimal expectedRegistrationCosts) {
        assertThat(applicationBilling.getBillingType()).isEqualTo(Billing.BillingType.APPLICATION);
        assertThat(applicationBilling.getInvoiceItem()).isNull();
        assertThat(applicationBilling.getId()).isNull();
        assertThat(applicationBilling.getRegistrationDetailType()).isEqualTo(registrationDetailType);
        assertThat(applicationBilling.getRegistrationCosts()).isEqualByComparingTo(expectedRegistrationCosts);
        assertThat(applicationBilling.getRegistrationFeeRubric()).isNotNull();
        assertThat(applicationBilling.getShippingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(applicationBilling.getPackingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(applicationBilling.getTotalCostNoVat()).isEqualByComparingTo(expectedRegistrationCosts);
        assertThat(applicationBilling.getTotalCostWithVat()).isEqualTo(expectedRegistrationCosts);
        assertThat(applicationBilling.getVat().getVatSubjectAmount()).isEqualTo(BigDecimal.ZERO);
        assertThat(applicationBilling.getVat().getVatAmount()).isEqualTo(BigDecimal.ZERO);
        assertThat(applicationBilling.getVat().getVatPercent()).isEqualTo(BigDecimal.ZERO);
    }

}
