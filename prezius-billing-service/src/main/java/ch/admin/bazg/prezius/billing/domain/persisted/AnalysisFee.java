package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@Table(name = "analysis_fee")
@Builder(toBuilder = true)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public class AnalysisFee {

    @Id
    @Setter(AccessLevel.NONE)
    UUID id = UUID.randomUUID();

    @Setter(AccessLevel.NONE)
    UUID orderId;

    @Setter(AccessLevel.NONE)
    String orderBusinessId;

    private BigDecimal packingFeeHours;

    @Enumerated(EnumType.STRING)
    private ControlOffice controlOffice;

    @OneToMany(mappedBy = "analysisFee", cascade = CascadeType.ALL)
    protected List<AnalysisPositionFee> analysisPositionFees;

    public static AnalysisFee createNew(final String orderBusinessId, final UUID orderId, final ControlOffice controlOffice) {
        final AnalysisFee analysisFee = new AnalysisFee();
        analysisFee.orderBusinessId = orderBusinessId;
        analysisFee.orderId = orderId;
        analysisFee.packingFeeHours = BigDecimal.ZERO;
        analysisFee.controlOffice = controlOffice;
        return analysisFee;
    }

    public Optional<AnalysisPositionFee> getPositionFeeByPositionId(final UUID positionId) {
        return Optional.ofNullable(analysisPositionFees).orElse(List.of())
                .stream()
                .filter(analysisPositionFee -> analysisPositionFee.getPositionId().equals(positionId))
                .findFirst();
    }

    public void updatePackingFeeHours(final BigDecimal packingFeeHours) {
        this.packingFeeHours = packingFeeHours;
    }
}
