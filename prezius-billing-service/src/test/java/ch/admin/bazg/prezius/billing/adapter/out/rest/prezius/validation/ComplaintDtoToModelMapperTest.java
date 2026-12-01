package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.validation;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Complaint;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {ComplaintDtoToModelMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class ComplaintDtoToModelMapperTest {

    private final ComplaintDtoToModelMapper complaintDtoToModelMapper;

    @Test
    void toModelMap_whenValidDto_thenMapToModel() {
        final var positionId = UUID.randomUUID();
        final var complaintDto = new ComplaintDto(
                UUID.randomUUID(), positionId,
                true, 22, 33, new BigDecimal("2.75"));
        final var dtoMap = Map.of(positionId, complaintDto);

        final Map<UUID, Complaint> mappedMap = complaintDtoToModelMapper.toModelMap(dtoMap);

        assertThat(mappedMap)
                .hasSize(1)
                .containsKey(positionId);
        assertThat(mappedMap.get(positionId).positionId()).isEqualTo(complaintDto.positionId());
        assertThat(mappedMap.get(positionId).immediateCompliance()).isEqualTo(complaintDto.immediateCompliance());
        assertThat(mappedMap.get(positionId).contestedBatchCount()).isEqualTo(complaintDto.contestedBatchCount());
        assertThat(mappedMap.get(positionId).contestedPieceCount()).isEqualTo(complaintDto.contestedPieceCount());
        assertThat(mappedMap.get(positionId).complaintControlFeeHours()).isEqualTo(complaintDto.complaintControlFeeHours());
    }

    @Test
    void toModelMap_whenImmediateComplianceIsNull_thenMapToNull() {
        final var positionId = UUID.randomUUID();
        final var complaintDto = new ComplaintDto(
                UUID.randomUUID(), UUID.randomUUID(),
                null, 22, 33, BigDecimal.ONE);
        final var dtoMap = Map.of(positionId, complaintDto);

        final Map<UUID, Complaint> mappedMap = complaintDtoToModelMapper.toModelMap(dtoMap);

        assertThat(mappedMap)
                .hasSize(1)
                .containsKey(positionId);
        assertThat(mappedMap.get(positionId).positionId()).isEqualTo(complaintDto.positionId());
        assertThat(mappedMap.get(positionId).immediateCompliance()).isNull();
        assertThat(mappedMap.get(positionId).contestedBatchCount()).isEqualTo(complaintDto.contestedBatchCount());
        assertThat(mappedMap.get(positionId).contestedPieceCount()).isEqualTo(complaintDto.contestedPieceCount());
    }

    @Test
    void toModelMap_whenContestedCountsAreNull_thenDefaultToZero() {
        final var positionId = UUID.randomUUID();
        final var complaintDto = new ComplaintDto(
                UUID.randomUUID(), positionId,
                true, null, null, new BigDecimal("1.50"));
        final var dtoMap = Map.of(positionId, complaintDto);

        final Map<UUID, Complaint> mappedMap = complaintDtoToModelMapper.toModelMap(dtoMap);

        assertThat(mappedMap.get(positionId).contestedBatchCount()).isZero();
        assertThat(mappedMap.get(positionId).contestedPieceCount()).isZero();
    }
}

