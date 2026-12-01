package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;

public interface StoreAnalysisPositionFeePort {

    AnalysisPositionFee store(AnalysisPositionFee analysisFee);
}
