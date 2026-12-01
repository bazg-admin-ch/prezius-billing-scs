package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;

public interface StoreHallmarkingFeePort {

    HallmarkingFee store(HallmarkingFee hallmarkingFee);
}
