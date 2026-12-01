package ch.admin.bazg.prezius.billing.application.implementation.publishcreatesalesorder;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

class CreateSalesOrderResendFailedException extends PreziusBusinessLogicException {
    CreateSalesOrderResendFailedException(final List<UUID> processedInvoiceIds, final Map<UUID, String> failures) {
        super("Resending PajarCreateSalesOrderCommand failed for invoices %s; processed invoices: %s"
                .formatted(failures, processedInvoiceIds));
    }
}
