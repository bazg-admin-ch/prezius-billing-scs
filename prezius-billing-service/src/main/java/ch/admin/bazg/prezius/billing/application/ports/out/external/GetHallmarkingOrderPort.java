package ch.admin.bazg.prezius.billing.application.ports.out.external;

import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;

import java.util.UUID;

public interface GetHallmarkingOrderPort {

    HallmarkingOrder getById(UUID id);
}
