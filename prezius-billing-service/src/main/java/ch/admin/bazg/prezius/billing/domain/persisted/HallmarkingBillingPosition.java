package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "billing_position")
@Getter
public class HallmarkingBillingPosition implements BillingPosition {

    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "POSITION_NUMBER")
    private int positionNumber;

    @Column(name = "GOODS_TYPE")
    @Enumerated(EnumType.STRING)
    private GoodsType goodsType;

    @Column(name = "CATEGORY")
    @Enumerated(EnumType.STRING)
    private Category category;

    @Column(name = "SILVER")
    private boolean silver;

    @Column(name = "GOLD")
    private boolean gold;

    @Column(name = "PLATINUM")
    private boolean platinum;

    @Column(name = "PALLADIUM")
    private boolean palladium;

    @Column(name = "FINENESS")
    private String fineness;

    @Column(name = "BATCH_COUNT")
    private int notContestedBatchCount;

    @Column(name = "PIECE_COUNT")
    private int notContestedPieceCount;

    @Column(name = "CLIENT_REFERENCE")
    private String clientReference;

    @Column(name = "HALLMARKING_METHOD")
    @Enumerated(EnumType.STRING)
    private AggregatedHallmarkingMethod hallmarkingMethod;

    @Column(name = "HALLMARKING_TYPE")
    @Enumerated(EnumType.STRING)
    private HallmarkingType hallmarkingType;

    @Column(name = "PRICE_PER_PIECE")
    private BigDecimal pricePerPiece;

    @Column(name = "PRICE")
    private BigDecimal price;

    @ManyToOne
    @JoinColumn(name = "BILLING_ID")
    private HallmarkingBilling billing;

    public static HallmarkingBillingPosition createNew(
            final int positionNumber,
            final GoodsType goodsType,
            final Category category,
            final boolean silver,
            final boolean gold,
            final boolean platinum,
            final boolean palladium,
            final String fineness,
            final int notContestedBatchCount,
            final int notContestedPieceCount,
            final String clientReference,
            final AggregatedHallmarkingMethod hallmarkingMethod,
            final HallmarkingType hallmarkingType,
            final BigDecimal pricePerPiece,
            final BigDecimal price) {
        return new HallmarkingBillingPosition(
                null, positionNumber,
                goodsType, category,
                silver, gold,
                platinum, palladium,
                fineness, notContestedBatchCount,
                notContestedPieceCount, clientReference,
                hallmarkingMethod, hallmarkingType, pricePerPiece,
                price, null
        );
    }

    @Override
    public void updateBilling(final Billing billing) {
        this.billing = (HallmarkingBilling) billing;
    }

    @Override
    public UUID getPositionId() {
        return null;
    }

}
