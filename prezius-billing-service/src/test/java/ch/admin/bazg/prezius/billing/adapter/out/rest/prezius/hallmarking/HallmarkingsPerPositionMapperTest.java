package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.hallmarking;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {HallmarkingsPerPositionMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class HallmarkingsPerPositionMapperTest {

    private final HallmarkingsPerPositionMapper hallmarkingsPerPositionMapper;

    @Test
    void toModelMap_whenValidDto_thenMapToModel() {
        final UUID positionId1 = UUID.randomUUID();
        final UUID positionId2 = UUID.randomUUID();
        final var hallmarkingDto1Position1 = new GetHallmarkingOutputRestDto(
                UUID.randomUUID(), positionId1, "oid",
                HallmarkingType.DOUBLE, HallmarkingMethod.MECHANICAL, "ref1",
                LocalDateTime.now()
        );
        final var hallmarkingDto2Position1 = new GetHallmarkingOutputRestDto(
                UUID.randomUUID(), positionId1, "oid",
                HallmarkingType.SINGLE_INTERNATIONAL, HallmarkingMethod.MECHANICAL, "ref2",
                LocalDateTime.now()
        );
        final var hallmarkingDto1Position2 = new GetHallmarkingOutputRestDto(
                UUID.randomUUID(), positionId2, "oid",
                HallmarkingType.SINGLE_SWISS, HallmarkingMethod.LASER, "ref3",
                LocalDateTime.now()
        );
        final Map<UUID, List<GetHallmarkingOutputRestDto>> mapDto = Map.of(
                positionId1, List.of(hallmarkingDto1Position1, hallmarkingDto2Position1),
                positionId2, List.of(hallmarkingDto1Position2)
        );

        final var mapped = hallmarkingsPerPositionMapper.toModelMap(mapDto);

        assertThat(mapped).hasSize(2);
        assertThat(mapped.get(positionId1)).hasSize(2);
        assertThat(mapped.get(positionId2)).hasSize(1);
        assertThat(mapped.get(positionId1).getFirst()).usingRecursiveComparison().isEqualTo(hallmarkingDto1Position1);
        assertThat(mapped.get(positionId1).get(1)).usingRecursiveComparison().isEqualTo(hallmarkingDto2Position1);
        assertThat(mapped.get(positionId2).getFirst()).usingRecursiveComparison().isEqualTo(hallmarkingDto1Position2);
    }

}