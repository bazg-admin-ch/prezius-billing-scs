package ch.admin.bazg.prezius.billing.application.service.search;

import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.persistence.criteria.Expression;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class InvoiceSpecification {

    public static Specification<Invoice> createdBetween(final LocalDateTime start, final LocalDateTime end) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.between(root.get("creationDate"), start, end);
    }

    public static Specification<Invoice> officeIn(final List<ControlOffice> offices) {
        return (root, query, criteriaBuilder) ->
                root.get("office").in(offices);
    }

    public static Specification<Invoice> officeNotIn(final List<ControlOffice> offices){
        return (root, query, criteriaBuilder) ->
                root.get("office").in(offices).not();
    }

    public static Specification<Invoice> hasBusinessId(final String businessId) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("businessId"), businessId);
    }

    public static Specification<Invoice> businessIdContainsIgnoreCase(final String searchTerm) {
        return (root, query, criteriaBuilder) -> {
            // Search for invoices whose businessId contains the search term (case-insensitive)
            // E.g., searching for "123" should find invoice with businessId "INVOICE_123"
            // E.g., searching for "nvoIce_" should find invoice with businessId "INVOICE_123"
            final Expression<String> businessIdPath = root.get("businessId");
            final var searchPattern = criteriaBuilder.literal("%" + searchTerm.toLowerCase() + "%");
            final var lowerBusinessId = criteriaBuilder.lower(businessIdPath);
            return criteriaBuilder.like(lowerBusinessId, searchPattern);
        };
    }

    public static Specification<Invoice> businessIdIn(final List<String> businessIds) {
        return (root, query, criteriaBuilder) ->
                root.get("businessId").in(businessIds);
    }

    public static Specification<Invoice> businessPartnerIdIn(final List<String> businessPartnerIds) {
        return (root, query, criteriaBuilder) ->
                root.get("businessPartnerId").in(businessPartnerIds);
    }

    public static Specification<Invoice> intermediaryBusinessPartnerIdIn(final List<String> intermediaryBusinessPartnerIds) {
        return (root, query, criteriaBuilder) ->
                root.get("intermediaryBusinessPartnerId").in(intermediaryBusinessPartnerIds);
    }

    public static Specification<Invoice> billableKindIn(final List<BillableKind> billableKinds) {
        return (root, query, criteriaBuilder) ->
                root.get("billableKind").in(billableKinds);
    }

}
