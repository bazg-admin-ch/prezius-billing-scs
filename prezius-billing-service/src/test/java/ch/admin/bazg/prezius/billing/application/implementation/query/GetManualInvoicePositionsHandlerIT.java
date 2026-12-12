package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetManualInvoicePositionsQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetManualInvoicePositionsHandlerIT extends ITBase {

    private static final AuthorizationInfo CAN_ACCESS_ALL = AuthorizationInfo.createCanAccessAll();

    private final GetManualInvoicePositionsHandler handlerUnderTest;

    @Test
    void givenManualInvoiceExists_whenQuerying_thenReturnPositionsAndVersion() {
        final List<ManualBillingPosition> positions = new ArrayList<>();
        positions.add(ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00")));
        positions.add(ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("50.00")));

        final var manualBilling = ManualBilling.createNew(
                positions,
                new BigDecimal("150.00"),
                new BigDecimal("150.00"),
                Vat.zeroVat()
        );

        final var invoiceItem = InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling));
        final var invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(invoiceItem))));

        final var output = handlerUnderTest.query(invoice.getId(), CAN_ACCESS_ALL);

        assertThat(output).isNotNull();
        assertThat(output.invoiceVersion()).isEqualTo(invoice.getVersion());
        assertThat(output.positions()).hasSize(2);
        assertThat(output.positions().getFirst().positionId()).isEqualTo(positions.getFirst().getId());
        assertThat(output.positions().getFirst().feeRubric()).isEqualTo(FeeRubric.HALLMARKING);
        assertThat(output.positions().getFirst().costNoVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(output.positions().getFirst().costWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(output.positions().get(1).positionId()).isEqualTo(positions.get(1).getId());
        assertThat(output.positions().get(1).feeRubric()).isEqualTo(FeeRubric.OTHER_SERVICES_NO_VAT);
        assertThat(output.positions().get(1).costNoVat()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(output.positions().get(1).costWithVat()).isEqualByComparingTo(new BigDecimal("50.00"));
    }

    @Test
    void givenManualInvoiceWithOutOfOrderPositions_whenQuerying_thenReturnPositionsOrderedByPositionNumber() {
        final var position3 = ManualBillingPosition.createNew(3, FeeRubric.SHIPPING_FEES_NO_VAT, new BigDecimal("25.00"));
        final var position1 = ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00"));
        final var position2 = ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("50.00"));

        final var manualBilling = ManualBilling.createNew(
                List.of(position3, position1, position2),
                new BigDecimal("175.00"),
                new BigDecimal("175.00"),
                Vat.zeroVat()
        );

        final var invoiceItem = InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling));
        final var invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(invoiceItem))));

        final var output = handlerUnderTest.query(invoice.getId(), CAN_ACCESS_ALL);

        assertThat(output.positions())
                .extracting(GetManualInvoicePositionsQuery.Output.Position::positionId)
                .containsExactly(position1.getId(), position2.getId(), position3.getId());
    }

    @Test
    void givenUnknownInvoiceId_whenQuerying_thenThrowInvoiceByIdNotFoundException() {
        final UUID nonExistingId = UUID.randomUUID();

        assertThatThrownBy(() -> handlerUnderTest.query(nonExistingId, CAN_ACCESS_ALL))
                .isInstanceOf(InvoiceByIdNotFoundException.class);
    }

    @ParameterizedTest
    @EnumSource(value = BillableKind.class, names = "MANUAL", mode = EnumSource.Mode.EXCLUDE)
    void givenNonManualInvoice_whenQuerying_thenThrowCannotCorrectNonManualInvoiceException(final BillableKind billableKind) {
        final var invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(billableKind)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));

        final UUID invoiceId = invoice.getId();
        assertThatThrownBy(() -> handlerUnderTest.query(invoiceId, CAN_ACCESS_ALL))
                .isInstanceOf(CannotCorrectNonManualInvoiceException.class);
    }

    @Test
    void givenInvoiceOfOtherTenant_whenQuerying_thenThrowAccessDeniedException() {
        final var invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual()))));

        final Tenant otherTenant = invoice.getTenant() == Tenant.BAZG ? Tenant.NE : Tenant.BAZG;
        final UUID invoiceId = invoice.getId();

        assertThatThrownBy(() -> handlerUnderTest.query(invoiceId, AuthorizationInfo.asTenant(otherTenant)))
                .isInstanceOf(AccessDeniedException.class);
    }
}
