package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class InvalidAnalysisOrderForBillingException extends PreziusBusinessLogicException {
    private static final String TEMPLATE_MESSAGE = "The AnalysisType of the provided AnalysisOrder (%s) is not billable.";

    public InvalidAnalysisOrderForBillingException(final AnalysisType analysisType) {
        super(TEMPLATE_MESSAGE.formatted(analysisType));
    }
}
