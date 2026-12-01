package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.order;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import ch.admin.bazg.prezius.common.dto.AnalysisOrderPublicRestDto;
import ch.admin.bazg.prezius.common.dto.AnalysisPositionPublicRestDto;
import ch.admin.bazg.prezius.common.publicEnum.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {AnalysisOrderResponseDtoMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class AnalysisOrderResponseDtoMapperTest {

    private final AnalysisOrderResponseDtoMapper analysisOrderResponseDtoMapper;

    @Test
    void whenPublicAnalysisOrderResponseDto_thenMapToAnalysisOrder() {
        final var analysisPositionDto = new AnalysisPositionPublicRestDto(
                UUID.randomUUID(), null,
                "order_123", 1, "description",
                false, BigDecimal.TEN
        );
        final var analysisOrderPublicRestDto = new AnalysisOrderPublicRestDto(
                UUID.randomUUID(), "order_123", ControlOffice.BASC,
                "123456", null, Invoicing.SINGLE_BILL,
                OrderStatus.SENT, List.of(analysisPositionDto), AnalysisType.CONFORMITY_EVALUATION,
                AnalysisOption.CLEAN_SOLUTION, false,
                true, true, false, false, "clientReference",
                LocalDateTime.now(), LocalDateTime.now()
        );

        final var result = analysisOrderResponseDtoMapper.toAnalysisOrder(analysisOrderPublicRestDto);

        assertThat(result.id()).isEqualTo(analysisOrderPublicRestDto.id());
        assertThat(result.orderBusinessId()).isEqualTo(analysisOrderPublicRestDto.orderBusinessId());
        assertThat(result.controlOffice()).isEqualTo(analysisOrderPublicRestDto.office());
        assertThat(result.intermediaryBusinessPartnerId()).isEqualTo(analysisOrderPublicRestDto.intermediaryBusinessPartnerId());
        assertThat(result.invoicing()).isEqualTo(analysisOrderPublicRestDto.invoicing());
        assertThat(result.analysisType()).isEqualTo(analysisOrderPublicRestDto.analysisType());
        assertThat(result.analysisOption()).isEqualTo(analysisOrderPublicRestDto.analysisOption());
        assertThat(result.arbitraryAnalysisNeeded()).isEqualTo(analysisOrderPublicRestDto.arbitraryAnalysisNeeded());
        assertThat(result.ag()).isEqualTo(analysisOrderPublicRestDto.ag());
        assertThat(result.au()).isEqualTo(analysisOrderPublicRestDto.au());
        assertThat(result.pd()).isEqualTo(analysisOrderPublicRestDto.pd());
        assertThat(result.pt()).isEqualTo(analysisOrderPublicRestDto.pt());
        assertThat(result.clientReference()).isEqualTo(analysisOrderPublicRestDto.clientReference());
        assertThat(result.positions()).hasSize(1);
        assertThat(result.positions().getFirst().id()).isEqualTo(analysisPositionDto.id());
        assertThat(result.positions().getFirst().orderId()).isEqualTo(analysisPositionDto.orderId());
        assertThat(result.positions().getFirst().orderBusinessId()).isEqualTo(analysisPositionDto.orderBusinessId());
        assertThat(result.positions().getFirst().number()).isEqualTo(analysisPositionDto.number());
        assertThat(result.positions().getFirst().description()).isEqualTo(analysisPositionDto.description());
        assertThat(result.positions().getFirst().deliveryCost()).isEqualTo(analysisPositionDto.deliveryCost());
    }

    @Test
    void whenPublicAnalysisOrderResponseDtoList_thenMapToAnalysisOrderList() {
        final var analysisPositionDto = new AnalysisPositionPublicRestDto(
                UUID.randomUUID(), null,
                "order_123", 1, "description",
                false, BigDecimal.TEN
        );
        final var analysisOrderPublicRestDto = new AnalysisOrderPublicRestDto(
                UUID.randomUUID(), "order_123", ControlOffice.BASC,
                "123456", null, Invoicing.SINGLE_BILL,
                OrderStatus.SENT, List.of(analysisPositionDto), AnalysisType.CONFORMITY_EVALUATION,
                AnalysisOption.CLEAN_SOLUTION, true,
                true, true, false, true, "clientReference",
                LocalDateTime.now(), LocalDateTime.now()
        );

        final var resultList = analysisOrderResponseDtoMapper.toAnalysisOrderList(List.of(analysisOrderPublicRestDto));

        assertThat(resultList).hasSize(1);
        final var result = resultList.getFirst();
        assertThat(result.id()).isEqualTo(analysisOrderPublicRestDto.id());
        assertThat(result.orderBusinessId()).isEqualTo(analysisOrderPublicRestDto.orderBusinessId());
        assertThat(result.controlOffice()).isEqualTo(analysisOrderPublicRestDto.office());
        assertThat(result.intermediaryBusinessPartnerId()).isEqualTo(analysisOrderPublicRestDto.intermediaryBusinessPartnerId());
        assertThat(result.invoicing()).isEqualTo(analysisOrderPublicRestDto.invoicing());
        assertThat(result.analysisType()).isEqualTo(analysisOrderPublicRestDto.analysisType());
        assertThat(result.analysisOption()).isEqualTo(analysisOrderPublicRestDto.analysisOption());
        assertThat(result.arbitraryAnalysisNeeded()).isEqualTo(analysisOrderPublicRestDto.arbitraryAnalysisNeeded());
        assertThat(result.ag()).isEqualTo(analysisOrderPublicRestDto.ag());
        assertThat(result.au()).isEqualTo(analysisOrderPublicRestDto.au());
        assertThat(result.pd()).isEqualTo(analysisOrderPublicRestDto.pd());
        assertThat(result.pt()).isEqualTo(analysisOrderPublicRestDto.pt());
        assertThat(result.clientReference()).isEqualTo(analysisOrderPublicRestDto.clientReference());
        assertThat(result.positions()).hasSize(1);
        assertThat(result.positions().getFirst().id()).isEqualTo(analysisPositionDto.id());
        assertThat(result.positions().getFirst().orderId()).isEqualTo(analysisPositionDto.orderId());
        assertThat(result.positions().getFirst().orderBusinessId()).isEqualTo(analysisPositionDto.orderBusinessId());
        assertThat(result.positions().getFirst().number()).isEqualTo(analysisPositionDto.number());
        assertThat(result.positions().getFirst().description()).isEqualTo(analysisPositionDto.description());
        assertThat(result.positions().getFirst().deliveryCost()).isEqualTo(analysisPositionDto.deliveryCost());
    }

}