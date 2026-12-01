package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.billing.common.generators.HallmarkingPositionGenerator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingPositionTest {

    private final HallmarkingPositionGenerator positionGenerator = new HallmarkingPositionGenerator();

    @ParameterizedTest(name = "When ag {0}, au {1}, pd {2}, pt {3}, then return {4}")
    @CsvSource({
            "true, true, true, true, 4",
            "true, true, true, false, 3",
            "true, false, false, true, 2",
            "false, true, false, true, 2",
            "false, false, true, false, 1",
            "false, false, false, true, 1",
            "false, false, false, false, 0",

    })
    void calculateFee(final boolean au, final boolean ag, final boolean pd, final boolean pt, final int expectedCount) {
        final var position = positionGenerator.generate(p -> p
                        .ag(ag)
                        .au(au)
                        .pd(pd)
                        .pt(pt));
        assertThat(position.getMetalCount()).isEqualTo(expectedCount);
    }

}