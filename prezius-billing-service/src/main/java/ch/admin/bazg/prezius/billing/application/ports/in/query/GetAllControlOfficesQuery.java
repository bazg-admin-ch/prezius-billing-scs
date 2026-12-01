package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;

import java.util.List;

public interface GetAllControlOfficesQuery {

    List<ControlOffice> getAllControlOffices();

}