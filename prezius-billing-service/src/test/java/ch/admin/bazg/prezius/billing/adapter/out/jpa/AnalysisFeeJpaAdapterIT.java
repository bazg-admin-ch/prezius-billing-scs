package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFeeGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class AnalysisFeeJpaAdapterIT extends ITPersistenceBase {

    private final AnalysisFeeJpaAdapter adapterUnderTest;

    private final AnalysisFeeRepository analysisFeeRepository;

    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final AnalysisPositionFeeGenerator analysisPositionFeeGenerator = new AnalysisPositionFeeGenerator();

    private static final UUID ANALYSIS_FEE_ID = UUID.randomUUID();
    private static final AnalysisFee STORED_ANALYSIS_FEE = AnalysisFee
            .builder()
            .id(ANALYSIS_FEE_ID)
            .packingFeeHours(BigDecimal.ONE)
            .orderId(UUID.randomUUID())
            .orderBusinessId("order-business-id")
            .build();

    @Test
    void getByOrderId_whenFeeWithOrderIdWithFetchedPositionFeesExists_thenReturnOptionalFee() {
        final var orderId = UUID.randomUUID();
        final AnalysisFee savedFee = storageHelper.store(
                feeGenerator.generateForAnalysis(f -> f
                                .orderId(orderId)
                                .analysisPositionFees(List.of(analysisPositionFeeGenerator.generate()))));

        final Optional<AnalysisFee> optionalFee = this.adapterUnderTest.getByOrderIdWithFetchedPositionFees(orderId);

        assertThat(optionalFee).isPresent();
        assertThat(optionalFee.get().getOrderId()).isEqualTo(orderId);
        assertThat(optionalFee.get().getId())
                .isEqualTo(savedFee.getId());
        assertThat(optionalFee.get().getAnalysisPositionFees()).hasSize(1);
        assertThat(optionalFee.get().getAnalysisPositionFees().getFirst().getId()).isNotNull();
    }

    @Test
    void getByOrderId_whenFeeWithOrderIdWithFetchedPositionFeesDoesNotExist_thenReturnEmptyOptional() {
        final Optional<AnalysisFee> optionalFee = this.adapterUnderTest.getByOrderIdWithFetchedPositionFees(UUID.randomUUID());

        assertThat(optionalFee).isEmpty();
    }

    @Test
    void getByOrderBusinessId_whenFeeWithOrderIdExists_thenReturnOptionalFee() {
        final AnalysisFee savedFee = storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderBusinessId("businessId")));

        final Optional<AnalysisFee> optionalFee = this.adapterUnderTest.getByOrderBusinessId(savedFee.getOrderBusinessId());

        assertThat(optionalFee).isPresent();
        assertThat(optionalFee.get().getOrderId()).isEqualTo(savedFee.getOrderId());
        assertThat(optionalFee.get().getOrderBusinessId()).isEqualTo(savedFee.getOrderBusinessId());
        assertThat(optionalFee.get().getId())
                .isEqualTo(savedFee.getId());
    }

    @Test
    void getByOrderBusinessId_whenFeeWithOrderIdDoesNotExist_thenReturnEmptyOptional() {
        final Optional<AnalysisFee> optionalFee = this.adapterUnderTest.getByOrderBusinessId("id");

        assertThat(optionalFee).isEmpty();
    }

    @Test
    void store_whenAnalysisFeeStored_thenReturnedEntityPresentInDB() {
        this.adapterUnderTest.store(STORED_ANALYSIS_FEE);

        final Optional<AnalysisFee> analysisFeeOptional = this.analysisFeeRepository.findById(ANALYSIS_FEE_ID);

        assertThat(analysisFeeOptional).isPresent();
        assertThat(analysisFeeOptional.get().getId()).isEqualTo(ANALYSIS_FEE_ID);
    }
}
