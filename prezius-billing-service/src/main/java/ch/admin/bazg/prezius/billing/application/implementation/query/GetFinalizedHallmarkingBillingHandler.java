package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedHallmarkingBillingQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBillingPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceItemByBillableIdNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@TransactionalReadReplica
@Component
@RequiredArgsConstructor
class GetFinalizedHallmarkingBillingHandler implements GetFinalizedHallmarkingBillingQuery {

    private final GetBillingPort getBillingPort;
    private final GetHallmarkingFeePort getFeePort;

    @Override
    public Output getByOrder(final UUID orderId) {
        final var fee = getFeePort.getByOrderId(orderId).orElseThrow(() -> new FeeNotFoundException("orderId", orderId.toString()));
        return getBillingPort.getHallmarkingBillingByBillableId(orderId)
                .map(billing -> new Output(billing, fee))
                .orElseThrow(() -> new InvoiceItemByBillableIdNotFoundException(orderId, BillableKind.ORDER));
    }
}
