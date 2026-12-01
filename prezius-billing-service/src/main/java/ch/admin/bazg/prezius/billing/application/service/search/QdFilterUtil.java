package ch.admin.bazg.prezius.billing.application.service.search;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.quadrel.filter.QdFilter;
import ch.admin.bazg.quadrel.filter.QdFilterCategory;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class QdFilterUtil {
    private static final DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH);

    public static Specification<Invoice> getAllSpecifications(final QdFilter filter, Specification<Invoice> specification) {
        if (filter == null) {
            return specification;
        }
        specification = addCreationDateSpecification(filter, specification);
        specification = addBusinessPartnerSpecification(filter, specification);
        specification = addIntermediaryBusinessPartnerSpecification(filter, specification);
        specification = addOfficeNameSpecification(filter, specification);
        specification = addBillableKindSpecification(filter, specification);

        return specification;
    }

    private static List<String> getItemsOfCategory(final QdFilter filter, final String category) {
        for (final QdFilterCategory categories : filter.categories()) {
            if (categories.category().contains(category)) {
                return categories.items();
            }
        }
        return List.of();
    }

    private static boolean filterHasCategory(final QdFilter filter, final String category) {
        return filter.categories().stream().anyMatch(c -> c.category().contains(category));
    }

    private static Specification<Invoice> addCreationDateSpecification(final QdFilter filter, Specification<Invoice> specification) {
        final String categoryName = "creationDate";
        if (!filterHasCategory(filter, categoryName)) {
            return specification;
        }
        LocalDateTime start = LocalDateTime.now().minusYears(2000);
        LocalDateTime end = LocalDateTime.now().plusYears(2000);
        if(!getItemsOfCategory(filter, categoryName).get(0).isBlank()) {
                start = LocalDateTime.parse(Objects.requireNonNull(getItemsOfCategory(filter, categoryName)).getFirst(), inputFormatter);
        }
        if(!getItemsOfCategory(filter, categoryName).get(1).isBlank()) {
            end = LocalDateTime.parse(Objects.requireNonNull(getItemsOfCategory(filter, categoryName)).get(1), inputFormatter).plusDays(1);
        }

        specification = specification.and(InvoiceSpecification.createdBetween(start, end));
        return specification;
    }

    private static Specification<Invoice> addBusinessPartnerSpecification(final QdFilter filter, Specification<Invoice> specification) {
        final String categoryName = "businessPartner";
        if (!filterHasCategory(filter, categoryName)) {
            return specification;
        }
        specification = specification.and(InvoiceSpecification.businessPartnerIdIn(
                getItemsOfCategory(filter, categoryName))
        );
        return specification;
    }

    private static Specification<Invoice> addIntermediaryBusinessPartnerSpecification(final QdFilter filter, Specification<Invoice> specification) {
        final String categoryName = "intermediaryBusinessPartner";
        if (!filterHasCategory(filter, categoryName)) {
            return specification;
        }
        specification = specification.and(InvoiceSpecification.intermediaryBusinessPartnerIdIn(
                getItemsOfCategory(filter, categoryName))
        );
        return specification;
    }

    private static Specification<Invoice> addOfficeNameSpecification(final QdFilter filter, Specification<Invoice> specification) {
        final String categoryName = "officeName";
        if (!filterHasCategory(filter, categoryName)) {
            return specification;
        }
        specification = specification.and(InvoiceSpecification.officeIn(
                Objects.requireNonNull(getItemsOfCategory(filter, categoryName)).stream()
                        .map(ControlOffice::valueOf)
                        .toList())
        );
        return specification;
    }

    private static Specification<Invoice> addBillableKindSpecification(final QdFilter filter, Specification<Invoice> specification) {
        final String categoryName = "billableKind";
        if (!filterHasCategory(filter, categoryName)) {
            return specification;
        }
        specification = specification.and(InvoiceSpecification.billableKindIn(
                Objects.requireNonNull(getItemsOfCategory(filter, categoryName)).stream()
                        .map(ch.admin.bazg.prezius.billing.domain.BillableKind::valueOf)
                        .toList())
        );
        return specification;
    }
}
