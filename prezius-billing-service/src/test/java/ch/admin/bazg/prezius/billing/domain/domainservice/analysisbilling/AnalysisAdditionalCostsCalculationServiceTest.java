package ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling;

import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisAdditionalCostsCalculationServiceTest {

    private final AnalysisPositionGenerator positionGenerator = new AnalysisPositionGenerator();
    private final AnalysisOrderGenerator orderGenerator = new AnalysisOrderGenerator();
    private final FeeGenerator feeGenerator = new FeeGenerator();

    @Test
    void calculate_whenTwoPositions_thenReturnBilling() {
        final var position1 = positionGenerator.generate(p -> p.number(1).deliveryCost(new BigDecimal("7.50")));
        final var position2 = positionGenerator.generate(p -> p.number(2).deliveryCost(new BigDecimal("15.95")));
        final var order = orderGenerator.generate(o -> o.positions(List.of(position1, position2)));
        final var analysisFee = feeGenerator.generateForAnalysis(f -> f.packingFeeHours(new BigDecimal("0.5")));

        final var billing = AnalysisAdditionalCostsCalculationService.calculate(order, analysisFee);

        assertThat(billing.shippingCosts()).isEqualTo(new BigDecimal("23.45"));
        assertThat(billing.packingCosts()).isEqualTo(new BigDecimal("45.00"));
    }
}
