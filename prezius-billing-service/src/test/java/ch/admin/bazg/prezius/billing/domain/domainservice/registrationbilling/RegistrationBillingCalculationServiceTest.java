package ch.admin.bazg.prezius.billing.domain.domainservice.registrationbilling;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.exception.CostCalculationNotImplementedForTypeException;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegistrationBillingCalculationServiceTest {

    @Test
    void givenPurchaseRegistration_whenCalculate_thenReturnBillingFor2000Chf() {
        // when
        final RegistrationBilling billing = RegistrationBillingCalculationService.calculate(LicenceType.PURCHASE_REGISTRATION, LocalDate.now());

        // then
        assertThat(billing.getRegistrationDetailType()).isEqualTo(LicenceType.PURCHASE_REGISTRATION);
        assertThat(billing.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(2000));
        assertThat(billing.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.PURCHASE_MELTING_GOODS);
        assertThat(billing.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2000));
        assertThat(billing.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2000));
    }

    @Test
    void givenMeltersLicence_whenCalculate_thenReturnBillingFor1000Chf() {
        // when
        final RegistrationBilling billing = RegistrationBillingCalculationService.calculate(LicenceType.MELTERS_LICENCE, LocalDate.now());

        // then
        assertThat(billing.getRegistrationDetailType()).isEqualTo(LicenceType.MELTERS_LICENCE);
        assertThat(billing.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(billing.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);
        assertThat(billing.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(billing.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(1000));
    }

    @Test
    void givenAssayerLicence_whenCalculate_thenReturnBillingFor5000Chf() {
        // when
        final RegistrationBilling billing = RegistrationBillingCalculationService.calculate(LicenceType.ASSAYER_LICENCE, LocalDate.now());

        // then
        assertThat(billing.getRegistrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
        assertThat(billing.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(billing.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.PROFESSIONAL_LICENSE_TRADER);
        assertThat(billing.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(billing.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(5000));
    }

    @Test
    void givenAdditionalLicenceForTradingInBankingRegisteredBeforePreviousYear_whenCalculate_thenReturnBillingForFull5000Chf() {
        // given
        final int previousYear = LocalDate.now().getYear() - 1;
        final var registeredOn = LocalDate.of(previousYear - 1, 6, 15);

        // when
        final RegistrationBilling billing = RegistrationBillingCalculationService.calculate(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, registeredOn);

        // then
        assertThat(billing.getRegistrationDetailType()).isEqualTo(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
        assertThat(billing.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(billing.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.BANK_TRADE_FEES);
        assertThat(billing.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(billing.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(5000));
    }

    @ParameterizedTest(name = "registered in month {0} of previous year -> {1} CHF")
    @CsvSource({
            "1, 5000.00",
            "6, 2916.67",
            "7, 2500.00",
            "12, 416.67"
    })
    void givenAdditionalLicenceForTradingInBankingRegisteredInPreviousYear_whenCalculate_thenReturnProRatedBilling(
            final int registeredMonth, final BigDecimal expectedSurveillanceCosts) {
        // given
        final int previousYear = LocalDate.now().getYear() - 1;
        final var registeredOn = LocalDate.of(previousYear, registeredMonth, 1);

        // when
        final RegistrationBilling billing = RegistrationBillingCalculationService.calculate(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, registeredOn);

        // then
        assertThat(billing.getSurveillanceCosts()).isEqualByComparingTo(expectedSurveillanceCosts);
        assertThat(billing.getTotalCostNoVat()).isEqualByComparingTo(expectedSurveillanceCosts);
        assertThat(billing.getTotalCostWithVat()).isEqualByComparingTo(expectedSurveillanceCosts);
    }

    @ParameterizedTest
    @EnumSource(value = LicenceType.class,
                names = {"PURCHASE_REGISTRATION", "MELTERS_LICENCE", "ASSAYER_LICENCE", "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING"},
                mode = EnumSource.Mode.EXCLUDE)
    void givenUnsupportedLicenceType_whenCalculate_thenThrowCostCalculationNotImplementedForTypeException(final LicenceType licenceType) {
        assertThatThrownBy(() -> RegistrationBillingCalculationService.calculate(licenceType, LocalDate.now()))
                .isInstanceOf(CostCalculationNotImplementedForTypeException.class);
    }

    @ParameterizedTest
    @EnumSource(MarkType.class)
    void givenMarkType_whenCalculate_thenThrowCostCalculationNotImplementedForTypeException(final MarkType markType) {
        assertThatThrownBy(() -> RegistrationBillingCalculationService.calculate(markType, LocalDate.now()))
                .isInstanceOf(CostCalculationNotImplementedForTypeException.class);
    }
}

