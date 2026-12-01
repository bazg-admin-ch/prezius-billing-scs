package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.service.GenerateHallmarkingBillingService;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetHallmarkingBillingHandlerIT extends ITBase {

    @MockitoBean
    private GetHallmarkingOrderPort getHallmarkingOrderPort;
    @MockitoBean
    private GenerateHallmarkingBillingService generateHallmarkingBillingService;
    @MockitoBean
    private GetDocumentDeeplinkPort getDocumentDeeplinkPort;

    private final GetHallmarkingBillingHandler handlerUnderTest;

    private static final AuthorizationInfo CAN_ACCESS_ALL = AuthorizationInfo.createCanAccessAll();

    @Test
    void whenBillingAndFeeExist_thenReturnPersistedBilling() {
        final var orderId = UUID.randomUUID();
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(orderId)));
        final var storedFee = storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final var documentLink = "link";
        when(getDocumentDeeplinkPort.getCostsSummaryDocument(any())).thenReturn(documentLink);

        final var result = handlerUnderTest.getOrCalculateByOrder(orderId, CAN_ACCESS_ALL);

        assertThat(result.billing().getId()).isEqualTo(storedInvoiceItem.getBilling().getId());
        assertThat(result.fee().getId()).isEqualTo(storedFee.getId());
        assertThat(result.snapshot()).isFalse();
        assertThat(result.costsSummaryDocumentDeeplink()).isEqualTo(documentLink);
        assertThat(result.orderId()).isEqualTo(orderId);
        assertThat(result.orderBusinessId()).isEqualTo(storedInvoiceItem.getBillableBusinessId());
    }

    @Test
    void whenFeeExistsWithoutBilling_returnCalculatedSnapshot() {
        final var orderId = UUID.randomUUID();
        final var storedFee = storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final var hallmarkingOrder = hallmarkingOrderGenerator.generate(o -> o.orderId(orderId));
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billing(BillingGenerator.generateForHallmarking())));
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(hallmarkingOrder);
        when(generateHallmarkingBillingService.generate(eq(hallmarkingOrder), any())).thenReturn((HallmarkingBilling) storedInvoiceItem.getBilling());

        final var result = handlerUnderTest.getOrCalculateByOrder(orderId, CAN_ACCESS_ALL);

        assertThat(result.billing()).isEqualTo(storedInvoiceItem.getBilling());
        assertThat(result.fee().getId()).isEqualTo(storedFee.getId());
        assertThat(result.snapshot()).isTrue();
        assertThat(result.costsSummaryDocumentDeeplink()).isNull();
        assertThat(result.orderId()).isEqualTo(orderId);
        assertThat(result.orderBusinessId()).isEqualTo(hallmarkingOrder.orderBusinessId());
    }

    @Test
    void whenBillingAndFeeExistButUserFromAntoherOfficeTriesToAccess_thenThrowException() {
        final var orderId = UUID.randomUUID();
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(orderId).office(ControlOffice.BIEC)));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final var authInfoOnlyNeOffice = new AuthorizationInfo(false, List.of(), List.of(Tenant.NE));

        assertThrows(AccessDeniedException.class, () -> handlerUnderTest.getOrCalculateByOrder(orderId, authInfoOnlyNeOffice));
    }

    @Test
    void whenFeeExistsWithoutBillingButUserFromAntoherOfficeTriesToAccess_thenThrowException() {
        final var orderId = UUID.randomUUID();
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        final var hallmarkingOrder = hallmarkingOrderGenerator.generate(o -> o
                .controlOffice(ControlOffice.BIEC)
                .orderId(orderId));
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(hallmarkingOrder);
        final var authInfoOnlyNeOffice = new AuthorizationInfo(false, List.of(), List.of(Tenant.NE));

        assertThrows(AccessDeniedException.class, () -> handlerUnderTest.getOrCalculateByOrder(orderId, authInfoOnlyNeOffice));
    }

    @Test
    void whenFeeDoesNotExist_thenThrowException() {
        final var orderId = UUID.randomUUID();

        assertThrows(FeeNotFoundException.class, () -> handlerUnderTest.getOrCalculateByOrder(orderId, CAN_ACCESS_ALL));
    }

}