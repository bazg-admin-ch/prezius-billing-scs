package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAllControlOfficesQuery;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class GetControlOfficesHandler implements GetAllControlOfficesQuery {

    @Override
    public List<ControlOffice> getAllControlOffices() {
        return List.of(ControlOffice.values());
    }
}
