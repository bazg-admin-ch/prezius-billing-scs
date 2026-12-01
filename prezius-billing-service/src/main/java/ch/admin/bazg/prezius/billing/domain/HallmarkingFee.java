package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@Table(name = "fee")
@Builder(toBuilder = true)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public class HallmarkingFee {

    @Id
    @Setter(AccessLevel.NONE)
    UUID id = UUID.randomUUID();

    @Setter(AccessLevel.NONE)
    UUID orderId;

    @Setter(AccessLevel.NONE)
    String orderBusinessId;

    @Enumerated(EnumType.STRING)
    private ControlOffice controlOffice;

    private BigDecimal onSiteControlHallmarkingFeeHours;

    private BigDecimal onSiteTransferFeeHours;

    private boolean transferFeePackageActivated;

    private BigDecimal packingFeeHours;

    private BigDecimal additionalContractFee;

    private BigDecimal complaintFeeHours;

    public static HallmarkingFee createNew(final String orderBusinessId, final UUID orderId, final ControlOffice controlOffice) {
        final var hallmarkingFee = new HallmarkingFee();
        hallmarkingFee.orderBusinessId = orderBusinessId;
        hallmarkingFee.orderId = orderId;
        hallmarkingFee.controlOffice = controlOffice;
        hallmarkingFee.onSiteControlHallmarkingFeeHours = BigDecimal.ZERO;
        hallmarkingFee.onSiteTransferFeeHours = BigDecimal.ZERO;
        hallmarkingFee.transferFeePackageActivated = false;
        hallmarkingFee.packingFeeHours = BigDecimal.ZERO;
        hallmarkingFee.additionalContractFee = BigDecimal.ZERO;
        hallmarkingFee.complaintFeeHours = BigDecimal.ZERO;
        return hallmarkingFee;
    }

    public void update(final HallmarkingFee updatedHallmarkingFee) {
        this.onSiteControlHallmarkingFeeHours = updatedHallmarkingFee.getOnSiteControlHallmarkingFeeHours();
        this.onSiteTransferFeeHours = updatedHallmarkingFee.getOnSiteTransferFeeHours();
        this.transferFeePackageActivated = updatedHallmarkingFee.isTransferFeePackageActivated();
        this.packingFeeHours = updatedHallmarkingFee.getPackingFeeHours();
        this.additionalContractFee = updatedHallmarkingFee.getAdditionalContractFee();
    }

    public void updateComplaintFeeHours(final BigDecimal complaintFeeHours) {
        this.complaintFeeHours = complaintFeeHours;
    }
}
