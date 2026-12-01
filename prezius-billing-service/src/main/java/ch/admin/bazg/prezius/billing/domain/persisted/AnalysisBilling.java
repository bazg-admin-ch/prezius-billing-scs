package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.domainservice.BigDecimalScaleService;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalAnalysisBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Convert;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Entity
@DiscriminatorValue("ANALYSIS_ORDER")
public class AnalysisBilling extends Billing {

    @Enumerated(EnumType.STRING)
    private AnalysisType analysisType;
    @Enumerated(EnumType.STRING)
    private AnalysisOption analysisOption;
    private boolean arbitraryAnalysisNeeded;
    private String clientReference;

    @Convert(converter = MetalConverter.class)
    private List<Metal> metals = new ArrayList<>();

    @OneToMany(mappedBy = "billing", cascade = CascadeType.ALL)
    protected List<AnalysisBillingPosition> analysisPositions;

    protected AnalysisBilling() {
        super.billingType = BillingType.ANALYSIS_ORDER;
    }

    public static AnalysisBilling createNew(
            final AnalysisType analysisType,
            final AnalysisOption analysisOption,
            final boolean arbitraryAnalysisNeeded,
            final String clientReference,
            final List<Metal> metals,
            final AdditionalAnalysisBillingCosts additionalCosts,
            final BigDecimal totalCostNoVat,
            final BigDecimal totalCostWithVat,
            final Vat vat,
            final List<AnalysisBillingPosition> billingPositions) {
        final var analysisBilling = new AnalysisBilling();
        analysisBilling.analysisPositions = billingPositions;
        analysisBilling.analysisType = analysisType;
        analysisBilling.analysisOption = analysisOption;
        analysisBilling.arbitraryAnalysisNeeded = arbitraryAnalysisNeeded;
        analysisBilling.clientReference = clientReference;
        analysisBilling.metals = metals;
        analysisBilling.shippingCosts = additionalCosts.shippingCosts();
        analysisBilling.packingCosts = additionalCosts.packingCosts();
        analysisBilling.totalCostNoVat = totalCostNoVat;
        analysisBilling.totalCostWithVat = totalCostWithVat;
        analysisBilling.vat = vat;
        return analysisBilling;
    }

    public List<BillingPosition> getBillingPositions() {
        return analysisPositions.stream()
                                   .map(BillingPosition.class::cast)
                                   .toList();
    }

    @Override
    public List<UpdatedPosition> toCancellationPositions() {
        final boolean withVat = vat != null && vat.getVatPercent() != null && vat.getVatPercent().compareTo(BigDecimal.ZERO) > 0;
        final List<UpdatedPosition> positions = new ArrayList<>();
        final FeeRubric analysisRubric = withVat
                ? FeeRubric.ANALYSIS_AND_EXPERTISE_WITH_VAT
                : FeeRubric.ANALYSIS_AND_EXPERTISE_NO_VAT;
        final FeeRubric otherRubric = withVat
                ? FeeRubric.OTHER_SERVICES_WITH_VAT
                : FeeRubric.OTHER_SERVICES_NO_VAT;
        final FeeRubric shippingRubric = withVat
                ? FeeRubric.SHIPPING_FEES_WITH_VAT
                : FeeRubric.SHIPPING_FEES_NO_VAT;

        if (analysisPositions != null) {
            analysisPositions.forEach(p -> positions.add(new UpdatedPosition(
                    analysisRubric, applyVat(p.getPrice(), withVat), BigDecimal.ZERO)));
        }
        if (packingCosts != null && packingCosts.compareTo(BigDecimal.ZERO) != 0) {
            positions.add(new UpdatedPosition(
                    otherRubric, applyVat(packingCosts, withVat), BigDecimal.ZERO));
        }
        if (shippingCosts != null && shippingCosts.compareTo(BigDecimal.ZERO) != 0) {
            positions.add(new UpdatedPosition(
                    shippingRubric, applyVat(shippingCosts, withVat), BigDecimal.ZERO));
        }
        return positions;
    }

    private BigDecimal applyVat(final BigDecimal amountNoVat, final boolean withVat) {
        if (amountNoVat == null) {
            return BigDecimal.ZERO;
        }
        if (!withVat) {
            return amountNoVat;
        }
        final BigDecimal vatMultiplier = BigDecimal.ONE.add(
                vat.getVatPercent().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        return BigDecimalScaleService.scaleTwoDigits(amountNoVat.multiply(vatMultiplier));
    }

    @Builder(toBuilder = true)
    @SuppressWarnings("unused")
    /* only used for creating a builder, that includes all child and parent fields. Lombok does not offer an automatic way for this
      Builder used in OrderGenerator because we do not want to expose unnecessary setters.
      Let Intellij generate new constructors when fields change
    * */
    public AnalysisBilling(
            final UUID id, final BillingType billingType, final InvoiceItem invoiceItem,
            final BigDecimal shippingCosts, final BigDecimal packingCosts, final BigDecimal totalCostNoVat, final BigDecimal totalCostWithVat,
            final Vat vat, final AnalysisType analysisType, final AnalysisOption analysisOption,
            final boolean arbitraryAnalysisNeeded, final String clientReference, final List<Metal> metals, List<AnalysisBillingPosition> analysisPositions) {
        super(id, billingType, invoiceItem, shippingCosts, packingCosts, totalCostNoVat, totalCostWithVat, vat);
        this.analysisType = analysisType;
        this.analysisOption = analysisOption;
        this.arbitraryAnalysisNeeded = arbitraryAnalysisNeeded;
        this.clientReference = clientReference;
        this.metals = metals;
        this.analysisPositions = analysisPositions;
    }

    static class MetalConverter implements AttributeConverter<Metal, String> {

        @Override
        public String convertToDatabaseColumn(final Metal attribute) {
            if (attribute == null) {
                return null;
            }
            return attribute.name();
        }

        @Override
        public Metal convertToEntityAttribute(final String dbData) {
            if (dbData == null) {
                return null;
            }
            return Metal.valueOf(dbData);
        }
    }
}
