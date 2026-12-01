package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;

public interface StoreAnalysisFeePort {

    AnalysisFee store(AnalysisFee analysisFee);
}
