package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;

public record InvoiceDetails(Invoice invoice, InvoiceRecipient invoiceRecipient, BusinessPartner intermediaryBusinessPartner) {
}
