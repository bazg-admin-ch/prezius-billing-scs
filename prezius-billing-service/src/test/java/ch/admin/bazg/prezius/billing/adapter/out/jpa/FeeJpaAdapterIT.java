package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class FeeJpaAdapterIT extends ITPersistenceBase {

    private final HallmarkingHallmarkingFeeJpaAdapter adapterUnderTest;

    private final HallmarkingFeeRepository hallmarkingFeeRepository;
    private final AnalysisFeeRepository analysisFeeRepository;
    private final FeeGenerator feeGenerator = new FeeGenerator();

    @Test
    void findHallmarkingFeeByOrderBusinessId_whenFeeWithOrderBusinessIdExist_thenReturnOptionalFee() {
        final String orderBusinessId = "orderBusinessId";

        final HallmarkingFee savedHallmarkingFee = this.hallmarkingFeeRepository.save(feeGenerator.generateForHallmarking(f -> f.orderBusinessId(orderBusinessId)));

        final Optional<HallmarkingFee> optionalFee = this.adapterUnderTest.getByOrderBusinessId(orderBusinessId);

        assertThat(optionalFee).isPresent();
        assertThat(optionalFee.get().getOrderBusinessId()).isEqualTo(orderBusinessId);
        assertThat(optionalFee.get().getId())
                .isEqualTo(savedHallmarkingFee.getId());
    }

    @Test
    void findHallmarkingFeeByOrderBusinessId_whenFeeWithOrderBusinessIdDontExist_thenReturnEmptyOptional() {
        final Optional<HallmarkingFee> optionalFee = this.adapterUnderTest.getByOrderBusinessId("orderBusinessId");

        assertThat(optionalFee).isEmpty();
    }

    @Test
    void findHallmarkingFeeByOrderId_whenFeeWithOrderIdExists_thenReturnOptionalFee() {
        final var orderId = UUID.randomUUID();
        final HallmarkingFee savedHallmarkingFee = this.hallmarkingFeeRepository.save(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));

        final Optional<HallmarkingFee> optionalFee = this.adapterUnderTest.getByOrderId(orderId);

        assertThat(optionalFee).isPresent();
        assertThat(optionalFee.get().getOrderId()).isEqualTo(orderId);
        assertThat(optionalFee.get().getId())
                .isEqualTo(savedHallmarkingFee.getId());
    }

    @Test
    void findHallmarkingFeeByOrderId_whenFeeWithOrderIdDoesNotExist_thenReturnEmptyOptional() {
        final Optional<HallmarkingFee> optionalFee = this.adapterUnderTest.getByOrderId(UUID.randomUUID());

        assertThat(optionalFee).isEmpty();
    }

    @Test
    void store_whenHallmarkingFee_thenStore() {
        final var feeToSave = feeGenerator.generateForHallmarking();

        final var result = adapterUnderTest.store(feeToSave);

        assertThat(result).isNotNull();
        final var found = hallmarkingFeeRepository.findById(feeToSave.getId()).orElseThrow();
        assertThat(found.getId()).isEqualTo(feeToSave.getId());
    }

}
