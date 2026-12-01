package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.order;

import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.dto.HallmarkingOrderPublicRestDto;
import ch.admin.bazg.prezius.common.dto.HallmarkingPositionPublicRestDto;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingLocation;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.RiskProfile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {PublicHallmarkingOrderResponseDtoMapperImpl.class})
class PublicHallmarkingOrderResponseDtoMapperTest {

    @Autowired
    private PublicHallmarkingOrderResponseDtoMapper mapperUnderTest;

    @Test
    void toModel_whenCalled_thenReturnMapped() {
        final var positionDto = new HallmarkingPositionPublicRestDto(
                null, null,
                null, 1, 1,
                1, null,
                false, false,
                false, false,
                "respMark", "tool", 2, 2,
                false, false,
                false, false,
                false, true, true,
                null,
                BigDecimal.TEN, Category.NORMAL, "fineness", "clientReference"
        );
        final var orderDto = new HallmarkingOrderPublicRestDto(
                UUID.randomUUID(), "order_123", ControlOffice.NOIC,
                "bpId", "intermediary", true,
                true, false, HallmarkingMethod.MECHANICAL,
                HallmarkingLocation.OFFICE, Invoicing.CLIENT_ACCOUNT, null,
                null, List.of(positionDto), RiskProfile.LOW,
                false
        );

        final var mapped = mapperUnderTest.toModel(orderDto);

        assertThat(mapped.orderId()).isEqualTo(orderDto.id());
        assertThat(mapped.orderBusinessId()).isEqualTo(orderDto.orderBusinessId());
        assertThat(mapped.controlOffice()).isEqualTo(orderDto.office());
        assertThat(mapped.businessPartnerId()).isEqualTo(orderDto.businessPartnerId());
        assertThat(mapped.intermediaryBusinessPartnerId()).isEqualTo(orderDto.intermediaryBusinessPartnerId());
        assertThat(mapped.certifiedMaterial()).isEqualTo(orderDto.certifiedMaterial());
        assertThat(mapped.hallmarkingLocation()).isEqualTo(orderDto.hallmarkingLocation());
        assertThat(mapped.invoicing()).isEqualTo(orderDto.invoicing());
        assertThat(mapped.positions()).hasSize(1);
        assertThat(mapped.positions().getFirst().id()).isEqualTo(positionDto.id());
    }

    @Test
    void toPositionModel_whenCalled_thenReturnMapped() {
        final var positionDto = new HallmarkingPositionPublicRestDto(
                UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID().toString(), 1, 1,
                1, null,
                false, false,
                false, false,
                "respMark", "tool", 2, 2,
                false, false,
                false, false,
                false, true, true,
                null,
                BigDecimal.TEN, Category.NORMAL, "fineness", "clientReference"
        );

        final var mapped = mapperUnderTest.toPositionModel(positionDto);

        assertThat(mapped.id()).isEqualTo(positionDto.id());
        assertThat(mapped.number()).isEqualTo(positionDto.number());
        assertThat(mapped.responsibilityMark()).isEqualTo(positionDto.responsibilityMark());
        assertThat(mapped.batchCount()).isEqualTo(positionDto.batchCount());
        assertThat(mapped.pieceCount()).isEqualTo(positionDto.pieceCount());
        assertThat(mapped.goodsType()).isEqualTo(positionDto.goodsType());
        assertThat(mapped.ag()).isEqualTo(positionDto.ag());
        assertThat(mapped.au()).isEqualTo(positionDto.au());
        assertThat(mapped.pd()).isEqualTo(positionDto.ag());
        assertThat(mapped.pt()).isEqualTo(positionDto.pt());
        assertThat(mapped.deliveryCost()).isEqualTo(positionDto.deliveryCost());
        assertThat(mapped.category()).isEqualTo(positionDto.category());
        assertThat(mapped.fineness()).isEqualTo(positionDto.fineness());
        assertThat(mapped.clientReference()).isEqualTo(positionDto.clientReference());
    }

}