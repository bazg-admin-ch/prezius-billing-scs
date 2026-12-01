package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisPositionFeeTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final AnalysisPositionFeeGenerator analysisPositionFeeGenerator = new AnalysisPositionFeeGenerator();

    @Test
    void createNew_whenCalled_thenReturnNewAnalysisPositionFee() {
        final var fee = feeGenerator.generateForAnalysis();
        final var overridePrice = BigDecimal.ONE;
        final var positionId = UUID.randomUUID();

        final var created = AnalysisPositionFee.createNew(overridePrice, positionId, fee);

        assertThat(created.getId()).isNull();
        assertThat(created.getOverridePrice()).isEqualTo(overridePrice);
        assertThat(created.getAnalysisFee()).isEqualTo(fee);
        assertThat(created.getPositionId()).isEqualTo(positionId);
    }

    @Test
    void updateOverridePrice_whenCalled_thenSetPrice() {
        final var positionFee = analysisPositionFeeGenerator.generate(pf -> pf.overridePrice(BigDecimal.ONE));
        final var newOverridePrice = BigDecimal.TEN;

        positionFee.updateOverridePrice(newOverridePrice);

        assertThat(positionFee.getOverridePrice()).isEqualTo(newOverridePrice);
    }

}