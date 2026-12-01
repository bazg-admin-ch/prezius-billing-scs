package ch.admin.bazg.prezius.billing.application.service.search;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.SearchInvoicesPort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.valueobjects.InvoiceDetails;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.quadrel.filter.QdFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class InvoiceSearchService {

    private final SearchInvoicesPort searchInvoicesPort;
    private final GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;

    public List<InvoiceDetails> searchByAuthInfoFilterAndBusinessId(
            final AuthorizationInfo authorizationInfo,
            final QdFilter filter,
            final String businessIdSearchString) {
        final Specification<Invoice> invoiceSpecification = createInvoiceSpecification(authorizationInfo, filter, businessIdSearchString);
        final var foundInvoices = searchInvoicesPort.findAll(invoiceSpecification);
        final var businessPartnerMap = getBusinessPartnersMap(foundInvoices);

        return foundInvoices
                .stream()
                .map(invoice -> mapToInvoiceDetails(invoice, businessPartnerMap))
                .toList();
    }

    private InvoiceDetails mapToInvoiceDetails(final Invoice invoice, final Map<String, BusinessPartner> businessPartnerMap) {
        final InvoiceRecipient invoiceRecipient = invoice.getRecipient(businessPartnerId -> Optional.ofNullable(businessPartnerMap.get(businessPartnerId))
                                                                                                  .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId)));
        final var intermediaryBusinessPartner = invoice.getIntermediaryBusinessPartnerId() != null
                ? Optional.ofNullable(businessPartnerMap.get(invoice.getIntermediaryBusinessPartnerId()))
                                              .orElseThrow(() -> new BusinessPartnerNotFoundException(invoice.getIntermediaryBusinessPartnerId()))
                : null;
        return new InvoiceDetails(invoice, invoiceRecipient, intermediaryBusinessPartner);
    }

    private Specification<Invoice> createInvoiceSpecification(final AuthorizationInfo authorizationInfo,
                                                              final QdFilter filter,
                                                              final String businessIdSearchString) {
        Specification<Invoice> specification = Specification.unrestricted();
        if (businessIdSearchString != null && !businessIdSearchString.isBlank()) {
            specification = createSpecificationOnlyWithBusinessIdSearchCriteria(specification, businessIdSearchString);
        }
        specification = createSpecificationByAuthInfo(
                specification, authorizationInfo);
        return createSpecificationByInputCriteria(specification, filter);
    }

    private Specification<Invoice> createSpecificationOnlyWithBusinessIdSearchCriteria(
            final Specification<Invoice> givenSpecification,
            final String inputSearchText) {
        return givenSpecification
                .and(InvoiceSpecification.businessIdContainsIgnoreCase(inputSearchText));
    }

    private static Specification<Invoice> createSpecificationByAuthInfo(
            final Specification<Invoice> givenSpecification,
            final AuthorizationInfo authorizationInfo) {

        if (authorizationInfo.canAccessAll()) {
            // if the user is allowed to see all control offices
            return givenSpecification;
        }

        final List<Specification<Invoice>> allowedAuthorizationSpecifications = new ArrayList<>();
        allowedAuthorizationSpecifications.add((root, query, criteriaBuilder) -> criteriaBuilder.disjunction());
        if (!authorizationInfo.allowedTenants().isEmpty()) {
            // If the user is from NE or BAZG
            allowedAuthorizationSpecifications.add(InvoiceSpecification.officeIn(
                    Arrays.stream(ControlOffice.values()).filter(office -> authorizationInfo.allowedTenants().contains(office.getTenant())).toList()));
        }
        if (!authorizationInfo.allowedBusinessPartners().isEmpty()) {
            // If the user is a business parter
            allowedAuthorizationSpecifications.add(InvoiceSpecification.businessPartnerIdIn(authorizationInfo.allowedBusinessPartners()));
            allowedAuthorizationSpecifications.add(InvoiceSpecification.intermediaryBusinessPartnerIdIn(authorizationInfo.allowedBusinessPartners()));
        }
        return givenSpecification.and(Specification.anyOf(allowedAuthorizationSpecifications));
    }

    private static Specification<Invoice> createSpecificationByInputCriteria(
            final Specification<Invoice> givenSpecification,
            final QdFilter filter) {
        return QdFilterUtil.getAllSpecifications(filter, givenSpecification);
    }

    private Map<String, BusinessPartner> getBusinessPartnersMap(final List<Invoice> invoices) {
        return getBusinessPartnersLocalPort.getAllByIds(extractAllBusinessPartnerIds(invoices))
                                           .stream()
                                           .collect(Collectors.toMap(BusinessPartner::getId, Function.identity()));
    }

    private List<String> extractAllBusinessPartnerIds(final List<Invoice> invoices) {
        return invoices.stream()
                .flatMap(invoice -> Stream.of(invoice.getBusinessPartnerId(), invoice.getIntermediaryBusinessPartnerId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
