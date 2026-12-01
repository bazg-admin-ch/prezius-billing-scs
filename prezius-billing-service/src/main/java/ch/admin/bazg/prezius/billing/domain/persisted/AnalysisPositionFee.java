package ch.admin.bazg.prezius.billing.domain.persisted;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Entity
@Table(name = "analysis_position_fee")
@Getter
public class AnalysisPositionFee {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID positionId;

    private BigDecimal overridePrice ;

    @ManyToOne
    @JoinColumn(name = "ANALYSIS_FEE_ID")
    private AnalysisFee analysisFee;

    public static AnalysisPositionFee createNew(
            final BigDecimal overridePrice,
            final UUID positionId,
            final AnalysisFee analysisFee) {
        return new AnalysisPositionFee(null, positionId, overridePrice, analysisFee);
    }

    public void updateOverridePrice(final BigDecimal overridePrice) {
        this.overridePrice = overridePrice;
    }

    public void updateAnalysisFee(final AnalysisFee analysisFee) {
        this.analysisFee = analysisFee;
    }
}
