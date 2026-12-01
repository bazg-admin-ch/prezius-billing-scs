package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingBillingPositionTest {

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var positionNumber = 35;
        final var goodsType = GoodsType.JEWELRY;
        final var category = Category.MULTI;
        final boolean silver = true;
        final boolean gold = true;
        final boolean platinum = true;
        final boolean palladium = true;
        final var fineness = "fineness";
        final var notContestedBatchCount = 3;
        final var notContestedPieceCount = 6;
        final var clientReference = "client";
        final var hallmarkingMethod = AggregatedHallmarkingMethod.MECHANICAL;
        final var hallmarkingType = HallmarkingType.DOUBLE;
        final var pricePerPiece = BigDecimal.ONE;
        final var totalPrice = BigDecimal.TEN;
        final HallmarkingBillingPosition newBillingPosition = HallmarkingBillingPosition.createNew(
                positionNumber, goodsType, category,
                silver, gold, platinum, palladium,
                fineness, notContestedBatchCount, notContestedPieceCount,
                clientReference, hallmarkingMethod, hallmarkingType,
                pricePerPiece, totalPrice);

        assertThat(newBillingPosition.getBilling()).isNull();
        assertThat(newBillingPosition.getId()).isNull();
        assertThat(newBillingPosition.getPositionNumber()).isEqualTo(positionNumber);
        assertThat(newBillingPosition.getGoodsType()).isEqualTo(goodsType);
        assertThat(newBillingPosition.getCategory()).isEqualTo(category);
        assertThat(newBillingPosition.isSilver()).isEqualTo(silver);
        assertThat(newBillingPosition.isGold()).isEqualTo(gold);
        assertThat(newBillingPosition.isPlatinum()).isEqualTo(platinum);
        assertThat(newBillingPosition.isPalladium()).isEqualTo(palladium);
        assertThat(newBillingPosition.getFineness()).isEqualTo(fineness);
        assertThat(newBillingPosition.getNotContestedBatchCount()).isEqualTo(notContestedBatchCount);
        assertThat(newBillingPosition.getNotContestedPieceCount()).isEqualTo(notContestedPieceCount);
        assertThat(newBillingPosition.getClientReference()).isEqualTo(clientReference);
        assertThat(newBillingPosition.getHallmarkingMethod()).isEqualTo(hallmarkingMethod);
        assertThat(newBillingPosition.getHallmarkingType()).isEqualTo(hallmarkingType);
        assertThat(newBillingPosition.getPricePerPiece()).isEqualTo(pricePerPiece);
        assertThat(newBillingPosition.getPrice()).isEqualTo(totalPrice);
    }

}