package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderRejectedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.ProcessRejectedSalesOrderUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class PajarSalesOrderRejectedEventAdapter {

    private final ProcessRejectedSalesOrderUseCase processRejectedSalesOrderUseCase;
    private final PajarSalesOrderRejectedInputMapper inputMapper;
    private final PajarFilterService pajarFilterService;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PajarSalesOrderRejectedEvent event) {
        final var input = inputMapper.toInput(event.getPayload());
        if (pajarFilterService.shouldProcess(event.getPayload().getSalesOrderRequestedBy())) {
            processRejectedSalesOrderUseCase.process(input);
        }
    }
}
