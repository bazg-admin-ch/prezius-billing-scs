package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFeeGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class AnalysisPositionFeeJpaAdapterIT extends ITPersistenceBase {

    private final AnalysisPositionFeeJpaAdapter adapterUnderTest;

    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final AnalysisPositionFeeGenerator analysisPositionFeeGenerator = new AnalysisPositionFeeGenerator();
    private final AnalysisPositionFeeRepository analysisPositionFeeRepository;

    @Test
    void getByPositionId_whenExist_thenReturnPositionFee() {
        final var positionId = UUID.randomUUID();
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf.positionId(positionId).overridePrice(null));
        final var analysisFee = storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(analysisPositionFee)))));

        final var result = this.adapterUnderTest.getByPositionId(positionId);

        assertThat(result)
                .isPresent()
                .map(AnalysisPositionFee::getId)
                .contains(analysisFee.getAnalysisPositionFees().getFirst().getId());
    }

    @Test
    void getByPositionId_whenDoesNotExist_thenReturnEmpty() {
        final var result = this.adapterUnderTest.getByPositionId(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    @Test
    void whenAnalysisPositionFeeExists_thenUpdateExisting() {
        final var positionId = UUID.randomUUID();
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf
                .positionId(positionId)
                .overridePrice(BigDecimal.ONE));
        final var storedAnalysisFee = storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(analysisPositionFee)))));

        adapterUnderTest.store(storedAnalysisFee.getAnalysisPositionFees().getFirst());

        assertThat(analysisPositionFeeRepository.count()).isEqualTo(1);
    }

    @Test
    void whenAnalysisPositionFeeDoesNotExist_thenCreateNew() {
        final var positionId = UUID.randomUUID();
        final var storedAnalysisFee = storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of()))));
        final var newAnalysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf.positionId(positionId).analysisFee(storedAnalysisFee));
        newAnalysisPositionFee.getAnalysisFee().getAnalysisPositionFees().add(newAnalysisPositionFee);

        adapterUnderTest.store(newAnalysisPositionFee);

        assertThat(analysisPositionFeeRepository.count()).isEqualTo(1);
        assertThat(analysisPositionFeeRepository.findByPositionId(positionId))
                .isPresent()
                .map(AnalysisPositionFee::getPositionId)
                .contains(newAnalysisPositionFee.getPositionId());
    }
}
