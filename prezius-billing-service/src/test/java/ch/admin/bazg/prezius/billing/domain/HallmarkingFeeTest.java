package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingFeeTest {

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "oid";

        final HallmarkingFee newFee = HallmarkingFee.createNew(orderBusinessId, orderId, ControlOffice.BASC);

        assertThat(newFee.getId()).isNotNull();
        assertThat(newFee.getOrderId()).isEqualTo(orderId);
        assertThat(newFee.getOrderBusinessId()).isEqualTo(orderBusinessId);
        assertThat(newFee.getControlOffice()).isEqualTo(ControlOffice.BASC);
        assertThat(newFee.getOnSiteControlHallmarkingFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newFee.getOnSiteTransferFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newFee.isTransferFeePackageActivated()).isFalse();
        assertThat(newFee.getPackingFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newFee.getAdditionalContractFee()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newFee.getComplaintFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

}