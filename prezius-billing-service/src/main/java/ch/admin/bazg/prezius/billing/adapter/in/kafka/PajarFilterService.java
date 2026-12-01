package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
class PajarFilterService {

    private static final String PREZIUS_SYSTEM_NAME = "PREZIUS";

    public boolean shouldProcess(final List<AvroDomainEventPublisher> salesOrdersRequestedBy) {
        return salesOrdersRequestedBy
                .stream()
                .allMatch(salesOrderRequestedBy -> salesOrderRequestedBy.getSystem().equals(PREZIUS_SYSTEM_NAME));
    }

    public boolean shouldProcess(final AvroDomainEventPublisher salesOrderRequestedBy) {
        return salesOrderRequestedBy.getSystem().equals(PREZIUS_SYSTEM_NAME);
    }

}
