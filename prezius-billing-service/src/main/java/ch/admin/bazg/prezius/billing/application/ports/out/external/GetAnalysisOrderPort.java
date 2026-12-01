package ch.admin.bazg.prezius.billing.application.ports.out.external;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;

import java.util.UUID;

public interface GetAnalysisOrderPort {

    AnalysisOrder getById(UUID id);
}
