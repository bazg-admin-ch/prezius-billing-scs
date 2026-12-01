package ch.admin.bazg.prezius.billing.application.ports.out.external;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Complaint;

import java.util.Map;
import java.util.UUID;

public interface GetComplaintsPort {

    Map<UUID, Complaint> getAllByOrderId(UUID orderId);
}