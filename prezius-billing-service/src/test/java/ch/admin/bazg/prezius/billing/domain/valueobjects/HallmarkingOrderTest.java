package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingPositionGenerator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingOrderTest {

    private final HallmarkingOrderGenerator orderGenerator = new HallmarkingOrderGenerator();
    private final HallmarkingPositionGenerator positionGenerator = new HallmarkingPositionGenerator();

    @Test
    void getTotalPieceCount_whenTwoPositions_thenReturnSum() {
        final var position1 = positionGenerator.generate(p -> p.pieceCount(3));
        final var position2 = positionGenerator.generate(p -> p.pieceCount(6));

        final var order = orderGenerator.generate(o -> o.positions(List.of(position1, position2)));

        assertThat(order.getTotalPieceCount()).isEqualTo(9);
    }

    @Test
    void getTotalPieceCount_whenPositionListIsEmpty_thenReturnZero() {
        final var order = orderGenerator.generate(o -> o.positions(List.of()));

        assertThat(order.getTotalPieceCount()).isZero();
    }

}