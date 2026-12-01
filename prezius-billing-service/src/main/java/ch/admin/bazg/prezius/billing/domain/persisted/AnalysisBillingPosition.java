package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Entity
@Table(name = "analysis_billing_position")
@Getter
public class AnalysisBillingPosition implements BillingPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID positionId;
    private int positionNumber;
    private String description;
    private BigDecimal price;

    @ManyToOne
    @JoinColumn(name = "BILLING_ID")
    private AnalysisBilling billing;

    public static AnalysisBillingPosition createNew(
            final UUID positionId,
            final int positionNumber,
            final String description,
            final BigDecimal price) {
        return new AnalysisBillingPosition(
                null, positionId, positionNumber, description, price, null
        );
    }

    @Override
    public void updateBilling(final Billing billing) {
        this.billing = (AnalysisBilling) billing;
    }

}
