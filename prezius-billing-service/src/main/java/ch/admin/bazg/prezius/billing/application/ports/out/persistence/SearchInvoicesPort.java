package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public interface SearchInvoicesPort {

    List<Invoice> findAll(Specification<Invoice> spec);
}