package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedAnalysisBillingQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBillingPort;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceItemByBillableIdNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;

import java.util.UUID;

@TransactionalReadReplica
@Component
@RequiredArgsConstructor
class GetFinalizedAnalysisBillingHandler implements GetFinalizedAnalysisBillingQuery {

    private final GetBillingPort getBillingPort;
    private final GetAnalysisFeePort getFeePort;

    @Override
    public Output getByOrderId(final UUID orderId) {
        final var fee = getFeePort.getByOrderIdWithFetchedPositionFees(orderId).orElseThrow(() -> new FeeNotFoundException("orderId", orderId.toString()));
        return getBillingPort.getAnalysisBillingByBillableId(orderId)
                .map(billing -> new Output(billing, fee))
                .orElseThrow(() -> new InvoiceItemByBillableIdNotFoundException(orderId, BillableKind.ORDER));
    }
}
