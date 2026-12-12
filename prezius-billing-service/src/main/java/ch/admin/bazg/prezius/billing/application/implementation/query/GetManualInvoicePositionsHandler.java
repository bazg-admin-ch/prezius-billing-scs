package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetManualInvoicePositionsQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
class GetManualInvoicePositionsHandler implements GetManualInvoicePositionsQuery {

    private final GetInvoicePort getInvoicePort;
    private final AccessibilityService accessibilityService;

    @Override
    public Output query(final UUID invoiceId, final AuthorizationInfo authorizationInfo) {
        final Invoice invoice = getInvoicePort.findById(invoiceId)
                .orElseThrow(() -> new InvoiceByIdNotFoundException(invoiceId));

        accessibilityService.validateAccessibility(invoice, authorizationInfo);

        if (invoice.getBillableKind() != BillableKind.MANUAL) {
            throw new CannotCorrectNonManualInvoiceException(invoice.getBusinessId(), invoice.getBillableKind());
        }

        final var positions = invoice.getManualBillingPositions().stream()
                .sorted(Comparator.comparingInt(ManualBillingPosition::getPositionNumber)
                        .thenComparing(ManualBillingPosition::getId))
                .map(pos -> new Output.Position(
                        pos.getId(),
                        pos.getFeeRubric(),
                        pos.getCostNoVat(),
                        pos.getCostWithVat()))
                .toList();

        return new Output(invoice.getVersion(), positions);
    }
}
