package ch.admin.bazg.prezius.billing.application.ports.out.persistence;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import java.time.LocalDate;
import java.util.List;
public interface FindExpiredInvoicesPort {
    List<Invoice> findExpiredInvoices(LocalDate today);
}
