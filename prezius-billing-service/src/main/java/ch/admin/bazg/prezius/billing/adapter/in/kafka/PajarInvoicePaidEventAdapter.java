package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoicePaidEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.MarkInvoiceAsPaidUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Component
@RequiredArgsConstructor
class PajarInvoicePaidEventAdapter {

    private final MarkInvoiceAsPaidUseCase markInvoiceAsPaidUseCase;
    private final PajarFilterService pajarFilterService;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PajarInvoicePaidEvent event) {
        final String externalInvoiceId = event.getPayload().getInvoiceId();
        final LocalDateTime paidAt = toLocalDateTime(event.getIdentity().getCreated());

        if (pajarFilterService.shouldProcess(event.getPayload().getSalesOrdersRequestedBy())) {
            markInvoiceAsPaidUseCase.process(externalInvoiceId, paidAt);
        }
    }

    private LocalDateTime toLocalDateTime(final Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneId.of("Europe/Zurich"));
    }

}

