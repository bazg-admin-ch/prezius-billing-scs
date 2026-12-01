package ch.admin.bazg.prezius.billing.application.ports.out.external;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface GetHallmarkingsPort {

    Map<UUID, List<Hallmarking>> getHallmarkingsPerPosition(final String orderBusinessId);
}
