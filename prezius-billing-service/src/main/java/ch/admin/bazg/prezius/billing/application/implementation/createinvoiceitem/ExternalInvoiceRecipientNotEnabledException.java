package ch.admin.bazg.prezius.billing.application.implementation.createinvoiceitem;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

class ExternalInvoiceRecipientNotEnabledException extends PreziusBusinessLogicException {

    ExternalInvoiceRecipientNotEnabledException() {
        super("External invoice recipients are not enabled for BAZG control offices");
    }
}
