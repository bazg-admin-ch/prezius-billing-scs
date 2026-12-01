package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CreateFeeHandlerIT extends ITBase {

    private final CreateFeeHandler handlerUnderTest;

    @MockitoBean
    private GetAnalysisOrderPort getAnalysisOrderPort;
    @MockitoBean
    private GetHallmarkingOrderPort getHallmarkingOrderPort;

    @Test
    void whenOrderTypeIsHallmarking_thenCreateHallmarkingFee() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "6555";
        final var controlOffice = ControlOffice.GDPC;
        final var order = hallmarkingOrderGenerator.generate(o -> o
                        .orderId(orderId)
                        .orderBusinessId(orderBusinessId)
                        .controlOffice(controlOffice));
        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);

        handlerUnderTest.process(OrderType.HALLMARKING, orderId);

        final var foundFee = hallmarkingFeeRepository.findByOrderId(orderId).orElseThrow();
        assertThat(foundFee.getOrderId()).isEqualTo(orderId);
        assertThat(foundFee.getOrderBusinessId()).isEqualTo(orderBusinessId);
        assertThat(foundFee.getControlOffice()).isEqualByComparingTo(controlOffice);
        assertThat(foundFee.getOnSiteControlHallmarkingFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(foundFee.getOnSiteTransferFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(foundFee.isTransferFeePackageActivated()).isFalse();
        assertThat(foundFee.getPackingFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(foundFee.getAdditionalContractFee()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(foundFee.getComplaintFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void whenOrderTypeIsAnalysis_thenCreateAnalysisFee() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "47985";
        final var controlOffice = ControlOffice.CDFC;
        final var order = analysisOrderGenerator.generate(o -> o
                .id(orderId)
                .orderBusinessId(orderBusinessId)
                .controlOffice(controlOffice));
        when(getAnalysisOrderPort.getById(orderId)).thenReturn(order);

        handlerUnderTest.process(OrderType.ANALYSIS, orderId);

        final var foundFee = analysisFeeRepository.findByOrderIdWithFetchedPositions(orderId).orElseThrow();
        assertThat(foundFee.getOrderId()).isEqualTo(orderId);
        assertThat(foundFee.getOrderBusinessId()).isEqualTo(orderBusinessId);
        assertThat(foundFee.getControlOffice()).isEqualTo(controlOffice);
        assertThat(foundFee.getPackingFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void whenOrderTypeIsHallmarkingAndFeeAlreadyExists_thenDoNothing() {
        final var orderId = UUID.randomUUID();
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));

        handlerUnderTest.process(OrderType.HALLMARKING, orderId);

        final var foundFee = hallmarkingFeeRepository.findByOrderId(orderId).orElseThrow();
        assertThat(foundFee.getOrderId()).isEqualTo(orderId);
        assertThat(hallmarkingFeeRepository.count()).isEqualTo(1);
    }

    @Test
    void whenOrderTypeIsAnalysisAndFeeAlreadyExists_thenDoNothing() {
        final var orderId = UUID.randomUUID();
        storageHelper.store(feeGenerator.generateForAnalysis(f -> f.orderId(orderId)));

        handlerUnderTest.process(OrderType.ANALYSIS, orderId);

        final var foundFee = analysisFeeRepository.findByOrderIdWithFetchedPositions(orderId).orElseThrow();
        assertThat(foundFee.getOrderId()).isEqualTo(orderId);
        assertThat(analysisFeeRepository.count()).isEqualTo(1);
    }

    @Test
    void whenOrderTypeIsNull_thenThrowConstraintViolationException() {
        final var orderId = UUID.randomUUID();

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(null, orderId));
    }

    @Test
    void whenOrderIdIsNull_thenThrowConstraintViolationException() {
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(OrderType.HALLMARKING, null));
    }

}