package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalHallmarkingBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.BillingPositionAmount;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Entity
@DiscriminatorValue("HALLMARKING_ORDER")
public class HallmarkingBilling extends Billing {

    @Column(name = "acceptance_fee")
    private BigDecimal acceptanceCosts;

    @Column(name = "on_site_control_hallmarking_fee")
    private BigDecimal onSiteControlHallmarkingCosts;

    @Column(name = "on_site_transfer_fee")
    private BigDecimal onSiteTransferCosts;

    @Column(name = "transfer_fee")
    private BigDecimal transferCosts;

    @Column(name = "complaint_control_fee")
    protected BigDecimal complaintControlCosts;

    @Column(name = "additional_contract_fee")
    protected BigDecimal additionalContractCosts;

    @ToString.Exclude
    @OneToMany(mappedBy = "billing", cascade = CascadeType.ALL)
    protected List<HallmarkingBillingPosition> hallmarkingPositions;

    protected HallmarkingBilling() {
        super.billingType = Billing.BillingType.HALLMARKING_ORDER;
    }

    public static HallmarkingBilling createNew(
            final AdditionalHallmarkingBillingCosts additionalCosts,
            final BigDecimal totalCostNoVat,
            final BigDecimal totalCostWithVat,
            final Vat vat,
            final List<HallmarkingBillingPosition> billingPositions) {
        final var hallmarkingBilling = new HallmarkingBilling();
        hallmarkingBilling.hallmarkingPositions = billingPositions;
        hallmarkingBilling.acceptanceCosts = additionalCosts.acceptanceCosts();
        hallmarkingBilling.shippingCosts = additionalCosts.shippingCosts();
        hallmarkingBilling.onSiteControlHallmarkingCosts = additionalCosts.onSiteControlHallmarkingCosts();
        hallmarkingBilling.onSiteTransferCosts = additionalCosts.onSiteTransferCosts();
        hallmarkingBilling.transferCosts = additionalCosts.transferCosts();
        hallmarkingBilling.packingCosts = additionalCosts.packingCosts();
        hallmarkingBilling.complaintControlCosts = additionalCosts.complaintControlCosts();
        hallmarkingBilling.additionalContractCosts = additionalCosts.additionalContractCosts();
        hallmarkingBilling.totalCostNoVat = totalCostNoVat;
        hallmarkingBilling.totalCostWithVat = totalCostWithVat;
        hallmarkingBilling.vat = vat;
        return hallmarkingBilling;
    }

    public List<BillingPosition> getBillingPositions() {
        return hallmarkingPositions.stream()
                                   .map(BillingPosition.class::cast)
                                   .toList();
    }

    @Override
    public List<UpdatedPosition> toCancellationPositions() {
        return getPositionAmounts().stream()
                .map(position -> new UpdatedPosition(position.feeRubric(), position.amountWithVat(), BigDecimal.ZERO))
                .toList();
    }

    public List<BillingPositionAmount> getPositionAmounts() {
        final List<BillingPositionAmount> positions = new ArrayList<>();
        if (hallmarkingPositions != null) {
            hallmarkingPositions.forEach(position -> positions.add(
                    new BillingPositionAmount(FeeRubric.HALLMARKING, position.getPrice())));
        }
        addPositionAmount(positions, FeeRubric.HALLMARKING, acceptanceCosts);
        addPositionAmount(positions, FeeRubric.HALLMARKING, onSiteControlHallmarkingCosts);
        addPositionAmount(positions, FeeRubric.HALLMARKING, onSiteTransferCosts);
        addPositionAmount(positions, FeeRubric.HALLMARKING, transferCosts);
        addPositionAmount(positions, FeeRubric.HALLMARKING, complaintControlCosts);
        addPositionAmount(positions, FeeRubric.HALLMARKING, additionalContractCosts);
        addPositionAmount(positions, FeeRubric.OTHER_SERVICES_NO_VAT, packingCosts);
        addPositionAmount(positions, FeeRubric.SHIPPING_FEES_NO_VAT, shippingCosts);
        return positions;
    }

    private static void addPositionAmount(final List<BillingPositionAmount> positions, final FeeRubric feeRubric, final BigDecimal amount) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) != 0) {
            positions.add(new BillingPositionAmount(feeRubric, amount));
        }
    }

    @Builder(toBuilder = true)
    @SuppressWarnings("unused")
    /* only used for creating a builder, that includes all child and parent fields. Lombok does not offer an automatic way for this
      Builder used in OrderGenerator because we do not want to expose unnecessary setters.
      Let Intellij generate new constructors when fields change
    * */
    public HallmarkingBilling(final UUID id, final BillingType billingType, final InvoiceItem invoiceItem,
                              final List<HallmarkingBillingPosition> hallmarkingPositions, final BigDecimal acceptanceCosts, final BigDecimal shippingCosts,
                              final BigDecimal onSiteControlHallmarkingCosts,
                              final BigDecimal onSiteTransferCosts, final BigDecimal transferCosts, final BigDecimal packingCosts, final BigDecimal complaintControlCosts,
                              final BigDecimal additionalContractCosts,
                              final BigDecimal totalCostNoVat, final BigDecimal totalCostWithVat, final Vat vat) {
        super(id, billingType, invoiceItem, shippingCosts, packingCosts,
              totalCostNoVat, totalCostWithVat, vat);
        this.hallmarkingPositions = hallmarkingPositions;
        this.acceptanceCosts = acceptanceCosts;
        this.onSiteControlHallmarkingCosts = onSiteControlHallmarkingCosts;
        this.onSiteTransferCosts = onSiteTransferCosts;
        this.transferCosts = transferCosts;
        this.complaintControlCosts = complaintControlCosts;
        this.additionalContractCosts = additionalContractCosts;
    }
}
