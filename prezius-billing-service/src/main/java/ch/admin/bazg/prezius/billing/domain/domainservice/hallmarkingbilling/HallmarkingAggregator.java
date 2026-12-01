package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class HallmarkingAggregator {

    public static AggregatedHallmarkingMethod aggregateHallmarkingMethod(final List<Hallmarking> hallmarkings) {
        boolean hasMechanical = hallmarkings
                .stream()
                .anyMatch(hallmarking -> hallmarking.hallmarkingMethod() == HallmarkingMethod.MECHANICAL);
        boolean hasLaser = hallmarkings
                .stream()
                .anyMatch(hallmarking -> hallmarking.hallmarkingMethod() == HallmarkingMethod.LASER);


        if (hasMechanical && hasLaser) {
            return AggregatedHallmarkingMethod.BOTH;
        } else {
            if (hasMechanical) {
                return AggregatedHallmarkingMethod.MECHANICAL;
            } else if (hasLaser) {
                return AggregatedHallmarkingMethod.LASER;
            }
        }
        return null;
    }

    public static HallmarkingType aggregateHallmarkingType(final List<Hallmarking> hallmarkings) {
        boolean hasSingleSwiss = hallmarkings
                .stream()
                .anyMatch(hallmarking -> hallmarking.hallmarkingType() == HallmarkingType.SINGLE_SWISS);
        boolean hasSingleInternational = hallmarkings
                .stream()
                .anyMatch(hallmarking -> hallmarking.hallmarkingType() == HallmarkingType.SINGLE_INTERNATIONAL);
        boolean hasDouble = hallmarkings
                .stream()
                .anyMatch(hallmarking -> hallmarking.hallmarkingType() == HallmarkingType.DOUBLE);
        if (hasDouble || (hasSingleSwiss && hasSingleInternational)) {
            return HallmarkingType.DOUBLE;
        } else {
            if (hasSingleSwiss) {
                return HallmarkingType.SINGLE_SWISS;
            } else if (hasSingleInternational) {
                return HallmarkingType.SINGLE_INTERNATIONAL;
            }
        }
        return null;
    }
}
