package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.service.GenerateAnalysisBillingService;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetAnalysisBillingsHandlerIT extends ITBase {

    private static final AuthorizationInfo CAN_ACCESS_ALL = AuthorizationInfo.createCanAccessAll();
    private final GetAnalysisBillingsHandler handlerUnderTest;
    @MockitoBean
    private GetAnalysisOrderPort getAnalysisOrderPort;
    @MockitoBean
    private GenerateAnalysisBillingService getAnalysisBillingService;
    @MockitoBean
    private GetDocumentDeeplinkPort getDocumentDeeplinkPort;

    @Test
    void whenBillingAndFeeExist_thenReturnPersistedBilling() {
        final var orderId = UUID.randomUUID();
        final var analysisOrder = analysisOrderGenerator.generate();

        final var billingPositionId1 = UUID.randomUUID();
        final var billingPositionId2 = UUID.randomUUID();
        final var overridePriceOfPosition1 = BigDecimal.valueOf(31.34);
        final var billing = BillingGenerator.generateForAnalysis(b -> b.analysisPositions(List.of(
                billingPositionGenerator.generateForAnalysis(bp -> bp.positionId(billingPositionId1)),
                billingPositionGenerator.generateForAnalysis(bp -> bp.positionId(billingPositionId2))
                                                                                                 )));
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForAnalysis(i -> i.billableId(orderId).billing(billing)));
        final var storedFee = storageHelper.store(feeGenerator.generateForAnalysis(
                f -> f
                        .orderId(orderId)
                        .analysisPositionFees(List.of(analysisPositionFeeGenerator.generate(apf -> apf.positionId(billingPositionId1).overridePrice(overridePriceOfPosition1))))));
        final var documentLink = "link";
        when(getDocumentDeeplinkPort.getCostsSummaryDocument(any())).thenReturn(documentLink);
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(analysisOrder);

        final var result = handlerUnderTest.getByOrderId(orderId, CAN_ACCESS_ALL);

        assertThat(result.analysisBilling().getId()).isEqualTo(storedInvoiceItem.getBilling().getId());
        assertThat(result.analysisBilling().getBillingPositions()).hasSize(2);
        assertThat(result.analysisBilling().getBillingPositions().getFirst().getPrice()).isNotNull();
        assertThat(result.analysisFee().getId()).isEqualTo(storedFee.getId());
        assertThat(result.analysisFee().getAnalysisPositionFees()).hasSize(1);
        assertThat(result.analysisFee().getAnalysisPositionFees().getFirst()).isNotNull();
        assertThat(result.snapshot()).isFalse();
        assertThat(result.costsSummaryDocumentDeeplink()).isEqualTo(documentLink);
        assertThat(result.overridePricePerPositionMap()).hasSize(1);
        assertThat(result.overridePricePerPositionMap()).containsEntry(billingPositionId1, overridePriceOfPosition1);
        assertThat(result.overridePricePerPositionMap().get(billingPositionId2)).isNull();
    }

    @Test
    void whenFeeExistsWithoutBilling_returnCalculatedSnapshot() {
        final var orderId = UUID.randomUUID();
        final var analysisOrder = analysisOrderGenerator.generate(o -> o.id(orderId));
        final var billingPositionId = UUID.randomUUID();
        final var overridePrice = BigDecimal.valueOf(34.99);
        final var billing = BillingGenerator.generateForAnalysis(b -> b.analysisPositions(List.of(
                billingPositionGenerator.generateForAnalysis(bp -> bp.positionId(billingPositionId))
                                                                                                 )));
        final var storedInvoiceItem = storageHelper.store(InvoiceItemGenerator.generateForHallmarking(i -> i.billing(billing)));
        final var storedFee = storageHelper.store(feeGenerator.generateForAnalysis(
                f -> f
                        .orderId(orderId)
                        .analysisPositionFees(List.of(analysisPositionFeeGenerator.generate(apf -> apf.positionId(billingPositionId).overridePrice(overridePrice))))));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(analysisOrder);
        when(getAnalysisBillingService.generate(eq(analysisOrder), any())).thenReturn((AnalysisBilling) storedInvoiceItem.getBilling());

        final var result = handlerUnderTest.getByOrderId(orderId, CAN_ACCESS_ALL);

        assertThat(result.analysisBilling().getId()).isEqualTo(storedInvoiceItem.getBilling().getId());
        assertThat(result.analysisBilling().getBillingPositions()).hasSize(1);
        assertThat(result.analysisBilling().getBillingPositions().getFirst().getPrice()).isNotNull();
        assertThat(result.analysisFee().getId()).isEqualTo(storedFee.getId());
        assertThat(result.snapshot()).isTrue();
        assertThat(result.costsSummaryDocumentDeeplink()).isNull();
        assertThat(result.overridePricePerPositionMap()).hasSize(1);
        assertThat(result.overridePricePerPositionMap()).containsEntry(billingPositionId, overridePrice);
    }

    @Test
    void whenBillingAndFeeExistButUserFromAnotherOfficeTriesToAccess_thenThrowException() {
        final var orderId = UUID.randomUUID();
        final var analysisOrder = analysisOrderGenerator.generate();
        storageHelper.store(InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .billableId(orderId)
                        .office(ControlOffice.BIEC)));
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(analysisOrder);
        final var authInfoOnlyNeOffice = new AuthorizationInfo(false, List.of(), List.of(Tenant.NE));

        assertThrows(AccessDeniedException.class, () -> handlerUnderTest.getByOrderId(orderId, authInfoOnlyNeOffice));
    }

    @Test
    void whenFeeExistsWithoutBillingButUserFromAnotherOfficeTriesToAccess_thenThrowException() {
        final var orderId = UUID.randomUUID();
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));
        final var analysisOrder = analysisOrderGenerator.generate(o -> o
                .controlOffice(ControlOffice.BIEC)
                .id(orderId));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(analysisOrder);
        final var authInfoOnlyNeOffice = new AuthorizationInfo(false, List.of(), List.of(Tenant.NE));

        assertThrows(AccessDeniedException.class, () -> handlerUnderTest.getByOrderId(orderId, authInfoOnlyNeOffice));
    }

    @Test
    void whenFeeDoesNotExist_thenThrowException() {
        final var orderId = UUID.randomUUID();

        assertThrows(FeeNotFoundException.class, () -> handlerUnderTest.getByOrderId(orderId, CAN_ACCESS_ALL));
    }

}