package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.common.generators.HallmarkingGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingAggregatorTest {

    private final HallmarkingGenerator hallmarkingGenerator = new HallmarkingGenerator();

    @ParameterizedTest
    @CsvSource({
            "MECHANICAL, MECHANICAL, MECHANICAL",
            "LASER, LASER, LASER",
            "LASER, MECHANICAL, BOTH"
    })
    void aggregateHallmarkingMethod(final HallmarkingMethod method1, final HallmarkingMethod method2, final AggregatedHallmarkingMethod expectedMethod) {
        final var hallmarking1 = hallmarkingGenerator.generate(h -> h.hallmarkingMethod(method1));
        final var hallmarking2 = hallmarkingGenerator.generate(h -> h.hallmarkingMethod(method2));

        assertThat(HallmarkingAggregator.aggregateHallmarkingMethod(List.of(hallmarking1, hallmarking2))).isEqualTo(expectedMethod);
    }

    @ParameterizedTest
    @CsvSource({
            "SINGLE_INTERNATIONAL, SINGLE_INTERNATIONAL, SINGLE_INTERNATIONAL",
            "SINGLE_SWISS, SINGLE_SWISS, SINGLE_SWISS",
            "SINGLE_SWISS, SINGLE_INTERNATIONAL, DOUBLE",
            "DOUBLE, SINGLE_SWISS, DOUBLE",
            "DOUBLE, SINGLE_INTERNATIONAL, DOUBLE",
    })
    void aggregateHallmarkingType(final HallmarkingType type1, final HallmarkingType type2, final HallmarkingType expectedType) {
        final var hallmarking1 = hallmarkingGenerator.generate(h -> h.hallmarkingType(type1));
        final var hallmarking2 = hallmarkingGenerator.generate(h -> h.hallmarkingType(type2));

        assertThat(HallmarkingAggregator.aggregateHallmarkingType(List.of(hallmarking1, hallmarking2))).isEqualTo(expectedType);
    }

}