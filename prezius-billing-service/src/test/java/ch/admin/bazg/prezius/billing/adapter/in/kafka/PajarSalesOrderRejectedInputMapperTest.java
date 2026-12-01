package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.Item;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderRejectedPayload;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertThrows;

@ActiveProfiles("test")
@SpringBootTest(classes = {PajarSalesOrderRejectedInputMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class PajarSalesOrderRejectedInputMapperTest {

    private final PajarSalesOrderRejectedInputMapper mapperUnderTest;

    @Test
    void toInput_whenCalled_thenReturnMapped() {
        final var item = Item.newBuilder().setId("id").setMessage("message").setType("type").build();
        final var payload = PajarSalesOrderRejectedPayload.newBuilder().setSalesOrderRequestId(UUID.randomUUID().toString()).setItems(List.of(item)).build();

        final var mapped = mapperUnderTest.toInput(payload);
        assertThat(mapped.salesOrderRequestId()).hasToString(payload.getSalesOrderRequestId());
        assertThat(mapped.items()).hasSize(1);
        assertThat(mapped.items().getFirst().id()).isEqualTo(item.getId());
        assertThat(mapped.items().getFirst().message()).isEqualTo(item.getMessage());
    }

    @Test
    void toInput_whenCalledWithInvalidId_thenThrowException() {
        final var item = Item.newBuilder().setId("id").setMessage("message").setType("type").build();
        final var payload = PajarSalesOrderRejectedPayload.newBuilder().setSalesOrderRequestId("invalidId").setItems(List.of(item)).build();

        assertThrows(IllegalArgumentException.class, () -> mapperUnderTest.toInput(payload));
    }

}