package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.exception.HallmarkingFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class UpdateHallmarkingFeeHandlerIT extends ITBase {

    private final UpdateHallmarkingFeeHandler handlerUnderTest;
    @MockitoBean
    private GetHallmarkingOrderPort getHallmarkingOrderPort;

    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void updateBillingFeesOfOrder_whenHallmarkingFeeDoesNotExist_thenThrowHallmarkingFeeNotFoundException() {
        final HallmarkingOrder order = hallmarkingOrderGenerator.generate();
        when(this.getHallmarkingOrderPort.getById(order.orderId())).thenReturn(order);
        final HallmarkingFee hallmarkingFee = mock(HallmarkingFee.class);
        final UUID orderId = order.orderId();

        final var authorizationInfo = AuthorizationInfo.createCanAccessAll();
        assertThrows(HallmarkingFeeNotFoundException.class, () -> handlerUnderTest.process(orderId, hallmarkingFee, authorizationInfo));
    }

    @Test
    void updateHallmarkingFees_whenHallmarkingFeeExist_thenUpdate() {
        final HallmarkingOrder order = hallmarkingOrderGenerator.generate();

        final HallmarkingFee hallmarkingFeeUpdate = this.feeGenerator.generateForHallmarking(hf -> hf.additionalContractFee(BigDecimal.ONE)
                                                                                                     .complaintFeeHours(BigDecimal.ONE)
                                                                                                     .packingFeeHours(BigDecimal.ONE)
                                                                                                     .onSiteTransferFeeHours(BigDecimal.ONE)
                                                                                                     .onSiteControlHallmarkingFeeHours(BigDecimal.ONE));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(order.orderId())));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(order.businessPartnerId())));
        when(getHallmarkingOrderPort.getById(order.orderId())).thenReturn(order);

        this.handlerUnderTest.process(order.orderId(), hallmarkingFeeUpdate, AuthorizationInfo.createCanAccessAll());

        final Optional<HallmarkingFee> feeOptional = this.hallmarkingFeeRepository.findByOrderId(order.orderId());
        final HallmarkingFee updatedHallmarkingFee = feeOptional.orElse(null);
        assertThat(updatedHallmarkingFee).isNotNull();
        assertThat(updatedHallmarkingFee.getOnSiteControlHallmarkingFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(hallmarkingFeeUpdate.getOnSiteControlHallmarkingFeeHours());
        assertThat(updatedHallmarkingFee.getOnSiteTransferFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(hallmarkingFeeUpdate.getOnSiteTransferFeeHours());
        assertThat(updatedHallmarkingFee.getPackingFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(hallmarkingFeeUpdate.getPackingFeeHours());
        assertThat(updatedHallmarkingFee.isTransferFeePackageActivated()).isEqualTo(hallmarkingFeeUpdate.isTransferFeePackageActivated());
        assertThat(updatedHallmarkingFee.getAdditionalContractFee()).usingComparator(BigDecimal::compareTo).isEqualTo(hallmarkingFeeUpdate.getAdditionalContractFee());
    }
}
