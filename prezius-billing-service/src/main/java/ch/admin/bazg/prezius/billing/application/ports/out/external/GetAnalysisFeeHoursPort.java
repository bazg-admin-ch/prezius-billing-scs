package ch.admin.bazg.prezius.billing.application.ports.out.external;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public interface GetAnalysisFeeHoursPort {

    Map<UUID, BigDecimal> getAnalysisFeeHoursPerPosition(final UUID orderId);
}
