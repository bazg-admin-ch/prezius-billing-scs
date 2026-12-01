package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.billing.domain.valueobjects.order.Order;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import lombok.Builder;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Builder(toBuilder = true)
public record AnalysisOrder(
        UUID id,
        String orderBusinessId,
        ControlOffice controlOffice,
        String businessPartnerId,
        String intermediaryBusinessPartnerId,
        Invoicing invoicing,
        List<AnalysisPosition> positions,
        AnalysisType analysisType,
        AnalysisOption analysisOption,
        boolean arbitraryAnalysisNeeded,
        boolean ag,
        boolean au,
        boolean pd,
        boolean pt,
        String clientReference
) implements Order, AnalysisOrderCostInfo {

    public List<Metal> metalsList() {
        final List<Metal> metals = new ArrayList<>();
        if (this.au()) {
            metals.add(Metal.GOLD);
        }
        if (this.ag()) {
            metals.add(Metal.SILVER);
        }
        if (this.pd()) {
            metals.add(Metal.PALLADIUM);
        }
        if (this.pt()) {
            metals.add(Metal.PLATINUM);
        }

        return metals;
    }

    @Override
    public UUID orderId() {
        return id;
    }

    @Override
    public OrderType orderType() {
        return OrderType.ANALYSIS;
    }
}