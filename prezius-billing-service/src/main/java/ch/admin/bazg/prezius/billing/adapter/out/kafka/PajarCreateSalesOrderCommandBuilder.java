package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.InvoicingItem;
import ch.admin.bazg.pajar.infrastructure.kafka.event.InvoicingRequest;
import ch.admin.bazg.pajar.infrastructure.kafka.event.LanguageCode;
import ch.admin.bazg.pajar.infrastructure.kafka.event.OrderConditionsIn;
import ch.admin.bazg.pajar.infrastructure.kafka.event.OrderHeaderIn;
import ch.admin.bazg.pajar.infrastructure.kafka.event.OrderItemsIn;
import ch.admin.bazg.pajar.infrastructure.kafka.event.OrderPartner;
import ch.admin.bazg.pajar.infrastructure.kafka.event.OrderPartners;
import ch.admin.bazg.pajar.infrastructure.kafka.event.OrderSchedulesIn;
import ch.admin.bazg.pajar.infrastructure.kafka.event.OrderText;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PartnerAddress;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarCreateSalesOrderCommand;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarCreateSalesOrderPayload;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.domainservice.VatCalculator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.command.avro.AvroCommandBuilder;
import lombok.Getter;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.COND_TYPE;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.CURRENCY;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.DISTR_CHAN;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.DIVISION;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.DOC_TYPE_CORRECTION;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.DOC_TYPE_INVOICE;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.FORMAT_COL;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.INCOTERMS1;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.INTERMEDIARY_PARTN_ROLE_1;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.INTERMEDIARY_PARTN_ROLE_2;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.ITEM_CATEG;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.ITEM_CATEG_STORNO;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.ITM_NUMBER;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_ANALYSIS_NO_VAT;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_ANALYSIS_WITH_VAT;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_OTHER_NO_VAT;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_OTHER_WITH_VAT;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_RESPONSIBILITY_MARK;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_SHIPPING_FEES_NO_VAT;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.MATERIAL_SHIPPING_FEES_WITH_VAT;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.PARTN_ROLE;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.PO_METHOD;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.REF_DOC_CA;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.REQ_QTY;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.SALES_ORG;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.salesGrp;
import static ch.admin.bazg.prezius.billing.adapter.out.kafka.InvoicingCreateSalesOrderCommandConstants.salesOff;

@Getter
class PajarCreateSalesOrderCommandBuilder extends AvroCommandBuilder<PajarCreateSalesOrderCommandBuilder, PajarCreateSalesOrderCommand> {

    private static final String CPD_PARTNER_NUMBER = "532600527";
    private static final String CPD_ADDRESS_LINK = "1";
    private static final ExternalRecipientPartnerAddressMapper PARTNER_ADDRESS_MAPPER = Mappers.getMapper(ExternalRecipientPartnerAddressMapper.class);

    private Invoice invoice;
    private ManualBilling manualBilling = null;
    private ApplicationBilling applicationBilling = null;
    private RegistrationBilling registrationBilling = null;
    private List<HallmarkingBilling> hallmarkingBillings = new ArrayList<>();
    private List<AnalysisBilling> analysisBillings = new ArrayList<>();
    private boolean correction = false;
    private InvoiceRecipient businessPartner;
    private BusinessPartner intermediaryBusinessPartner;
    private ControlOffice controlOffice;

    protected PajarCreateSalesOrderCommandBuilder() {
        super(PajarCreateSalesOrderCommand::new);
    }

    public static PajarCreateSalesOrderCommandBuilder builder() {
        return new PajarCreateSalesOrderCommandBuilder();
    }

    public PajarCreateSalesOrderCommandBuilder invoice(final Invoice invoice) {
        this.invoice = invoice;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder correction(final boolean correction) {
        this.correction = correction;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder manualBilling(final ManualBilling manualBilling) {
        this.manualBilling = manualBilling;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder applicationBilling(final ApplicationBilling applicationBilling) {
        this.applicationBilling = applicationBilling;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder registrationBilling(final RegistrationBilling registrationBilling) {
        this.registrationBilling = registrationBilling;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder hallmarkingBillings(final List<HallmarkingBilling> hallmarkingBillings) {
        this.hallmarkingBillings = hallmarkingBillings;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder analysisBillings(final List<AnalysisBilling> analysisBillings) {
        this.analysisBillings = analysisBillings;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder businessPartner(final InvoiceRecipient businessPartner) {
        this.businessPartner = businessPartner;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder intermediaryBusinessPartner(final BusinessPartner intermediaryBusinessPartner) {
        this.intermediaryBusinessPartner = intermediaryBusinessPartner;

        return this;
    }

    public PajarCreateSalesOrderCommandBuilder controlOffice(final ControlOffice controlOffice) {
        this.controlOffice = controlOffice;

        return this;
    }

    @Override
    public PajarCreateSalesOrderCommand build() {
        setPayload(buildPayload());

        return super.build();
    }

    @Override
    protected PajarCreateSalesOrderCommandBuilder self() {
        return this;
    }

    private PajarCreateSalesOrderPayload buildPayload() {
        return PajarCreateSalesOrderPayload.newBuilder()
                .setInvoiceRequest(InvoicingRequest.newBuilder()
                        .setOrderHeaderIn(buildHeaderIn())
                        .setPartners(buildPartners())
                        .setOrderPartners(buildOrderPartners())
                        .setPartnerAddress(buildPartnerAddress())
                        .setOrderText(buildOrderText())
                        .setInvoicingItems(buildInvoicingItems())
                        .build())
                .setSalesOrderRequestId(correction ? invoice.getCorrectionSalesOrderId().toString() : invoice.getId().toString())
                .build();
    }

    private OrderHeaderIn buildHeaderIn() {
        return OrderHeaderIn.newBuilder()
                .setDocType(correction ? DOC_TYPE_CORRECTION : DOC_TYPE_INVOICE)
                .setDistrChan(DISTR_CHAN)
                .setDivision(DIVISION)
                .setIncoterms1(INCOTERMS1)
                .setPurchNoC(correction ? invoice.getCorrection().getBusinessId() : invoice.getBusinessId())
                .setRefDoc(null)
                .setSalesGrp(salesGrp(controlOffice))
                .setSalesOff(salesOff(controlOffice))
                .setSalesOrg(SALES_ORG)
                .setCurrency(CURRENCY)
                .setPoMethod(PO_METHOD)
                .setOrdReason(null)
                .setPmnttrms(InvoicingCreateSalesOrderCommandConstants.paymentTerm(invoice))
                .build();
    }

    private List<OrderPartner> buildPartners() {
        final List<OrderPartner> partners = new ArrayList<>(List.of(buildPartner(PARTN_ROLE, recipientPartnerNumber())));

        if (intermediaryBusinessPartner != null) {
            // intermediaries must be defined with two different roles (business reasons)
            partners.add(buildPartner(INTERMEDIARY_PARTN_ROLE_1, intermediaryBusinessPartner.getId()));
            partners.add(buildPartner(INTERMEDIARY_PARTN_ROLE_2, intermediaryBusinessPartner.getId()));
        }

        return partners;
    }

    private OrderPartner buildPartner(final String partnRole, final String partnNumb) {
        return OrderPartner.newBuilder()
                .setPartnRole(partnRole)
                .setPartnNumb(partnNumb)
                .setItmNumber(ITM_NUMBER)
                .build();
    }

    private OrderPartners buildOrderPartners() {
        if (applicationBilling != null || invoice.getBillableKind() == BillableKind.APPLICATION) {
            return null; // for applications we do not need OrderPartners
        }
        return OrderPartners.newBuilder()
                .setPartnNumb(recipientPartnerNumber())
                .setPartnRole(PARTN_ROLE)
                .setAddrLink(businessPartner instanceof ExternalInvoiceRecipient ? CPD_ADDRESS_LINK : null)
                .build();
    }

    private String recipientPartnerNumber() {
        return businessPartner instanceof ExternalInvoiceRecipient ? CPD_PARTNER_NUMBER : businessPartner.getId();
    }

    private PartnerAddress buildPartnerAddress() {
        return businessPartner instanceof ExternalInvoiceRecipient recipient
                ? PARTNER_ADDRESS_MAPPER.toPartnerAddress(recipient, CPD_ADDRESS_LINK)
                : null;
    }

    private List<InvoicingItem> buildInvoicingItems() {
        if (correction) {
            return buildCorrectionInvoicingItems();
        }
        final boolean withVat = VatCalculator.isSwitzerlandOrLiechtenstein(businessPartner.getAddressCountry());
        final HashMap<String, BigDecimal> materialAmountMap = new HashMap<>();
        addHallmarkingBillings(materialAmountMap);
        addAnalysisBillings(materialAmountMap, withVat);
        addApplicationBilling(materialAmountMap);
        addRegistrationBilling(materialAmountMap);
        addManualBilling(materialAmountMap);
        final AtomicInteger itemNumber = new AtomicInteger(1);
        final LocalDate date = LocalDate.now();
        return materialAmountMap.keySet().stream()
                .map(material -> buildInvoicingItem(itemNumber.getAndIncrement(), material, materialAmountMap.get(material), date))
                .toList();
    }

    private List<InvoicingItem> buildCorrectionInvoicingItems() {
        final AtomicInteger itemNumber = new AtomicInteger(1);
        final LocalDate date = LocalDate.now();
        return aggregateCorrectionAmountsByMaterial(invoice.getCorrection().getPositionCorrectionSnapshot().updatedPositions())
                .entrySet().stream()
                .flatMap(entry -> buildCorrectionItemPair(itemNumber, entry.getKey(), entry.getValue(), date).stream())
                .toList();
    }

    private Map<String, MaterialCorrectionAmounts> aggregateCorrectionAmountsByMaterial(final List<UpdatedPosition> updatedPositions) {
        final Map<String, MaterialCorrectionAmounts> amountsByMaterial = new LinkedHashMap<>();
        updatedPositions.forEach(position -> amountsByMaterial.merge(
                withSapMaterialPrefix(position.feeRubric()),
                new MaterialCorrectionAmounts(position.previousAmountWithVat(), position.newAmountWithVat(),
                        position.previousAmountWithVat().compareTo(position.newAmountWithVat()) != 0),
                MaterialCorrectionAmounts::add));
        return amountsByMaterial;
    }

    private List<InvoicingItem> buildCorrectionItemPair(final AtomicInteger itemNumber, final String material, final MaterialCorrectionAmounts amounts, final LocalDate date) {
        if (!amounts.changed() || (amounts.previousAmount().signum() == 0 && amounts.newAmount().signum() == 0)) {
            return List.of();
        }
        final boolean hasPreviousAmount = amounts.previousAmount().signum() != 0;
        final boolean hasNewAmount = amounts.newAmount().signum() != 0;
        final InvoicingItem reversalItem = buildCorrectionItem(
                itemNumber.getAndIncrement(),
                material,
                hasPreviousAmount ? ITEM_CATEG_STORNO : ITEM_CATEG,
                hasPreviousAmount ? buildOrderConditionsIn(amounts.previousAmount().negate()) : null,
                date);
        final InvoicingItem replacementItem = buildCorrectionItem(
                itemNumber.getAndIncrement(),
                material,
                hasNewAmount ? ITEM_CATEG : ITEM_CATEG_STORNO,
                hasNewAmount ? buildOrderConditionsIn(amounts.newAmount()) : null,
                date);
        return List.of(reversalItem, replacementItem);
    }

    private InvoicingItem buildCorrectionItem(final int itemNumber, final String material, final String itemCateg, final OrderConditionsIn orderConditionsIn, final LocalDate date) {
        return InvoicingItem.newBuilder()
                .setItmNumber(itemNumber)
                .setOrderItemsIn(buildCorrectionOrderItemsIn(material, itemCateg, date))
                .setOrderSchedulesIn(buildOrderSchedulesIn())
                .setOrderConditionsIn(orderConditionsIn)
                .setOrderText(buildOrderText())
                .setBillableType(null)
                .build();
    }

    private OrderItemsIn buildCorrectionOrderItemsIn(final String material, final String itemCateg, final LocalDate date) {
        final InvoiceCorrection correction = invoice.getCorrection();
        return OrderItemsIn.newBuilder()
                .setMaterial(material)
                .setShortText(null)
                .setPurchNoC(correction.getBusinessId())
                .setServDate(date)
                .setRefDoc(correction.getReferencedSapSalesOrderId())
                .setRefDocCa(REF_DOC_CA)
                .setHgLvItem(null)
                .setItemCateg(itemCateg)
                .build();
    }

    private record MaterialCorrectionAmounts(BigDecimal previousAmount, BigDecimal newAmount, boolean changed) {
        MaterialCorrectionAmounts add(final MaterialCorrectionAmounts other) {
            return new MaterialCorrectionAmounts(
                    previousAmount.add(other.previousAmount()),
                    newAmount.add(other.newAmount()),
                    changed || other.changed());
        }
    }

    private void addManualBilling(final HashMap<String, BigDecimal> materialAmountMap) {
        if (manualBilling == null) {
            return;
        }
        manualBilling.getManualBillingPositions()
                .forEach(position -> addToMaterialAmountMap(
                        materialAmountMap,
                        withSapMaterialPrefix(position.getFeeRubric()),
                        position.getCostWithVat()));
    }

    private void addApplicationBilling(final HashMap<String, BigDecimal> materialAmountMap) {
        if (applicationBilling == null || (applicationBilling.getRegistrationCosts().compareTo(BigDecimal.ZERO) == 0)) {
            return;
        }
        final var materialNumber = applicationBilling.getRegistrationFeeRubric() == null ? null :
                withSapMaterialPrefix(applicationBilling.getRegistrationFeeRubric());
        addToMaterialAmountMap(materialAmountMap, materialNumber, applicationBilling.getRegistrationCosts());
    }

    private void addRegistrationBilling(final HashMap<String, BigDecimal> materialAmountMap) {
        if (registrationBilling == null || registrationBilling.getSurveillanceCosts().compareTo(BigDecimal.ZERO) == 0) {
            return;
        }
        final var materialNumber = registrationBilling.getSurveillanceFeeRubric() == null ? null :
                withSapMaterialPrefix(registrationBilling.getSurveillanceFeeRubric());
        addToMaterialAmountMap(materialAmountMap, materialNumber, registrationBilling.getSurveillanceCosts());
    }

    private String withSapMaterialPrefix(final FeeRubric feeRubric) {
        return "000000000" + feeRubric.getMaterialNumber();
    }

    private void addHallmarkingBillings(final HashMap<String, BigDecimal> materialAmountMap) {
        hallmarkingBillings.forEach(billing -> billing.getPositionAmounts().forEach(position ->
                addToMaterialAmountMap(materialAmountMap, withSapMaterialPrefix(position.feeRubric()), position.amountWithVat())));
    }

    private void addAnalysisBillings(final HashMap<String, BigDecimal> materialAmountMap, final boolean withVat) {
        analysisBillings.forEach(billing -> {
            billing.getBillingPositions().forEach(billingPosition ->
                    addToMaterialAmountMap(materialAmountMap, getMaterialAnalysis(withVat), addVatToAmount(billingPosition.getPrice(), businessPartner.getAddressCountry()))
            );
            if (billing.getPackingCosts().compareTo(BigDecimal.ZERO) != 0) {
                addToMaterialAmountMap(materialAmountMap, getMaterialOther(withVat), addVatToAmount(billing.getPackingCosts(), businessPartner.getAddressCountry()));
            }
            if (billing.getShippingCosts().compareTo(BigDecimal.ZERO) != 0) {
                final BigDecimal amount = withVat ?
                        addVatToAmount(billing.getShippingCosts(), businessPartner.getAddressCountry()) : billing.getShippingCosts();

                addToMaterialAmountMap(materialAmountMap, getMaterialShippingFees(withVat), amount);
            }
        });
    }

    private String getMaterialOther(final boolean withVat) {
        return withVat ? MATERIAL_OTHER_WITH_VAT : MATERIAL_OTHER_NO_VAT;
    }

    private String getMaterialAnalysis(final boolean withVat) {
        return withVat ? MATERIAL_ANALYSIS_WITH_VAT : MATERIAL_ANALYSIS_NO_VAT;
    }

    private String getMaterialShippingFees(final boolean withVat) {
        return withVat ? MATERIAL_SHIPPING_FEES_WITH_VAT : MATERIAL_SHIPPING_FEES_NO_VAT;
    }

    private void addToMaterialAmountMap(final HashMap<String, BigDecimal> materialAmountMap, final String key, final BigDecimal amount) {
        if (materialAmountMap.containsKey(key)) {
            materialAmountMap.put(key, materialAmountMap.get(key).add(amount));
        } else {
            materialAmountMap.put(key, amount);
        }
    }

    private BigDecimal addVatToAmount(final BigDecimal amount, final String addressCountry) {
        final Vat vat = VatCalculator.calculate(amount, addressCountry);
        return amount.add(vat.getVatAmount());
    }

    private InvoicingItem buildInvoicingItem(final int itemNumber, final String material, final BigDecimal amount, final LocalDate date) {

        final InvoicingItem.Builder builder = InvoicingItem.newBuilder()
                .setItmNumber(itemNumber)
                .setOrderItemsIn(buildOrderItemsIn(material, amount, date))
                .setOrderSchedulesIn(buildOrderSchedulesIn())
                .setOrderText(buildOrderText())
                .setBillableType(null); // This is the ID Type for Transparenza, and Prezius is not yet linked to Transparenza

        if (amount.compareTo(BigDecimal.ZERO) != 0) {
            builder.setOrderConditionsIn(buildOrderConditionsIn(amount));
        } else {
            builder.setOrderConditionsIn(null);
        }

        return builder.build();
    }

    private OrderItemsIn buildOrderItemsIn(final String material, final BigDecimal amount, final LocalDate date) {
        final OrderItemsIn.Builder builder = OrderItemsIn.newBuilder()
                .setMaterial(material)
                .setShortText(null) // Null here means that we will have standard description in the final invoice
                .setPurchNoC(invoice.getBusinessId())
                .setServDate(date)
                .setRefDoc(null)
                .setRefDocCa(null)
                .setHgLvItem(null);

        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            builder.setItemCateg(ITEM_CATEG);
        } else {
            builder.setItemCateg(null);
        }

        return builder.build();
    }

    private OrderSchedulesIn buildOrderSchedulesIn() {
        return OrderSchedulesIn.newBuilder()
                .setReqQty(REQ_QTY)
                .build();
    }

    private OrderConditionsIn buildOrderConditionsIn(final BigDecimal amount) {
        return OrderConditionsIn.newBuilder()
                .setCondType(COND_TYPE)
                .setCondValue(formatAmount(amount))
                .setCurrency(CURRENCY)
                .build();
    }

    private OrderText buildOrderText() {
        return OrderText.newBuilder()
                .setFormatCol(FORMAT_COL)
                .setLangu(getBusinessPartnerLanguage())
                .setTextId(null)
                .setTextLine(null)
                .build();
    }

    private String formatAmount(final BigDecimal amount) {
        return String.format(Locale.ENGLISH, "%.2f", amount);
    }

    private LanguageCode getBusinessPartnerLanguage() {
        if (businessPartner.getCorrespondenceLanguage().equalsIgnoreCase("de")) {
            return LanguageCode.D;
        } else if (businessPartner.getCorrespondenceLanguage().equalsIgnoreCase("fr")) {
            return LanguageCode.F;
        } else if (businessPartner.getCorrespondenceLanguage().equalsIgnoreCase("it")) {
            return LanguageCode.I;
        } else if (businessPartner.getCorrespondenceLanguage().equalsIgnoreCase("en")) {
            return LanguageCode.E;
        }

        return LanguageCode.D;
    }

    @Override
    protected String getServiceName() {
        return KafkaProducerContractConfig.SERVICE_NAME;
    }

    @Override
    protected String getSystemName() {
        return KafkaProducerContractConfig.SYSTEM_NAME;
    }
}
