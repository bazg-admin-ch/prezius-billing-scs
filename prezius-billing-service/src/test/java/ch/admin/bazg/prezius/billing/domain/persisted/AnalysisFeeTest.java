package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisFeeTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final AnalysisPositionFeeGenerator analysisPositionFeeGenerator = new AnalysisPositionFeeGenerator();

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "oid";

        final AnalysisFee newFee = AnalysisFee.createNew(orderBusinessId, orderId, ControlOffice.BASC);

        assertThat(newFee.getId()).isNotNull();
        assertThat(newFee.getOrderId()).isEqualTo(orderId);
        assertThat(newFee.getOrderBusinessId()).isEqualTo(orderBusinessId);
        assertThat(newFee.getControlOffice()).isEqualTo(ControlOffice.BASC);
        assertThat(newFee.getPackingFeeHours()).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getPositionFeeByPositionId_whenPositionFeeExists_thenReturnPositionFee() {
        final var positionFeeToFind = analysisPositionFeeGenerator.generate();
        final var otherPositionFee = analysisPositionFeeGenerator.generate();
        final var fee = feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(positionFeeToFind, otherPositionFee)));

        final var foundPositionFee = fee.getPositionFeeByPositionId(positionFeeToFind.getPositionId());

        assertThat(foundPositionFee)
                .isPresent()
                .contains(positionFeeToFind);
    }

    @Test
    void getPositionFeeByPositionId_whenPositionFeeWIthPositionIdDoesNotExists_thenReturnEmpty() {
        final var positionFee = analysisPositionFeeGenerator.generate();
        final var fee = feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(positionFee)));

        final var foundPositionFee = fee.getPositionFeeByPositionId(UUID.randomUUID());

        assertThat(foundPositionFee)
                .isEmpty();
    }

    @Test
    void getPositionFeeByPositionId_whenListIsNull_thenReturnEmpty() {
        final var fee = feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(null));

        final var foundPositionFee = fee.getPositionFeeByPositionId(UUID.randomUUID());

        assertThat(foundPositionFee)
                .isEmpty();
    }

}