package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetOrderIdHandlerIT extends ITBase {

    private final GetOrderIdHandler handlerUnderTest;

    @Test
    void whenHallmarkingFeeExists_thenReturnOrderId() {
        final var orderBusinessId = "oid678";
        final var orderId = UUID.randomUUID();
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f
                        .orderBusinessId(orderBusinessId)
                        .orderId(orderId)));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f
                        .orderBusinessId("otherId")
                        .orderId(UUID.randomUUID())
                                                               ));

        final var result = handlerUnderTest.getByOrderBusinessId(OrderType.HALLMARKING, orderBusinessId);

        assertThat(result).isEqualTo(orderId);
    }

    @Test
    void whenAnalysisFeeExists_thenReturnOrderId() {
        final var orderBusinessId = "oid734";
        final var orderId = UUID.randomUUID();
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f
                .orderBusinessId(orderBusinessId)
                .orderId(orderId)));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f
                                                                        .orderBusinessId("otherId")
                                                                        .orderId(UUID.randomUUID())
                                                               ));

        final var result = handlerUnderTest.getByOrderBusinessId(OrderType.ANALYSIS, orderBusinessId);

        assertThat(result).isEqualTo(orderId);
    }

    @Test
    void whenNoFeeExists_thenThrowException() {
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f
                                                          .orderBusinessId("otherId")
                                                          .orderId(UUID.randomUUID())
                                                               ));

        assertThrows(FeeNotFoundException.class, () -> handlerUnderTest.getByOrderBusinessId(OrderType.HALLMARKING, "requestedId"));
    }

    @Test
    void whenFeeOfOtherOrderTypeExists_thenThrowException() {
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f
                                                                        .orderBusinessId("otherId")
                                                                        .orderId(UUID.randomUUID())
                                                               ));

        assertThrows(FeeNotFoundException.class, () -> handlerUnderTest.getByOrderBusinessId(OrderType.ANALYSIS, "requestedId"));
    }

}