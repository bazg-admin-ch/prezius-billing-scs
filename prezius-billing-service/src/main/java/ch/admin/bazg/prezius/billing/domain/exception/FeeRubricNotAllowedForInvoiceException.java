package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class FeeRubricNotAllowedForInvoiceException extends PreziusBusinessLogicException {

    private static final String TEMPLATE_MESSAGE = "Fee rubric %s is not allowed for manual invoices of this employee.";

    public FeeRubricNotAllowedForInvoiceException(final FeeRubric feeRubric) {
        super(TEMPLATE_MESSAGE.formatted(feeRubric));
    }
}
