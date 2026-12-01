package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.temporal.ChronoUnit;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class InvoicingCreateSalesOrderCommandConstants {
    static final String DOC_TYPE_INVOICE = "ZKP0";
    static final String DOC_TYPE_CORRECTION = "ZKP5";
    static final String SALES_ORG = "KH00";
    static final String DISTR_CHAN = "KH";
    static final String DIVISION = "KH";
    static final String INCOTERMS1 = "FH";
    static final String CURRENCY = "CHF";
    static final String PO_METHOD = "KHPA";
    static final String PARTN_ROLE = "AG";
    static final String INTERMEDIARY_PARTN_ROLE_1 = "RE";
    static final String INTERMEDIARY_PARTN_ROLE_2 = "RG";
    static final String ITM_NUMBER = "0";
    static final String FORMAT_COL = "*";
    static final String REQ_QTY = "1";
    static final String COND_TYPE = "ZKH1";
    static final String TEXT_ID = "0002";
    static final String PAYMENT_TERM_30_DAYS = "ZB02";
    static final String PAYMENT_TERM_60_DAYS = "ZB03";
    static final String PAYMENT_TERM_90_DAYS = "ZB27";
    static final String ITEM_CATEG = "ZKHG";
    static final String ITEM_CATEG_STORNO = "ZKHD";
    static final String REF_DOC_CA = "C";
    static final String MATERIAL_RESPONSIBILITY_MARK = "000000000531000670";
    static final String MATERIAL_HALLMARKING = "000000000531000409";
    static final String MATERIAL_ANALYSIS_WITH_VAT = "000000000531000891";
    static final String MATERIAL_ANALYSIS_NO_VAT = "000000000531000740";
    static final String MATERIAL_OTHER_WITH_VAT = "000000000531002210";
    static final String MATERIAL_OTHER_NO_VAT = "000000000531002200";
    static final String MATERIAL_SHIPPING_FEES_NO_VAT = "000000000531003660";
    static final String MATERIAL_SHIPPING_FEES_WITH_VAT = "000000000531003700";

    static String salesGrp(final ControlOffice office) {
        if(List.of(ControlOffice.ZEMK, ControlOffice.BAZG).contains(office)) {
            return "KH0";
        } else {
            return "KH1";
        }
    }

    static String salesOff(final ControlOffice office) {
        return switch (office) {
            case BAZG, ZEMK -> "KNMH";
            case BIEC -> "KHF9";
            case NOIC -> "KHA3";
            case VSGC -> "KHI8";
            case CFEC -> "KP04";
            case GDPC -> "KM04";
            case ZFHC -> "KP00";
            case BASC -> "KHB8";
            case CDFC -> throw new IllegalArgumentException("Can't send InvoicingCreateSalesOrderCommand for CDFC office");
        };
    }

    static String paymentTerm(final Invoice invoice) {
        if (invoice.getPaymentDueOn() == null) {
            return PAYMENT_TERM_30_DAYS;
        }
        if (invoice.getCreationDate() == null) {
            throw new IllegalArgumentException("Cannot determine payment term without an invoice creation date");
        }

        final long paymentDueDays = ChronoUnit.DAYS.between(invoice.getCreationDate().toLocalDate(), invoice.getPaymentDueOn());
        if (paymentDueDays == 30) {
            return PAYMENT_TERM_30_DAYS;
        }
        if (paymentDueDays == 60) {
            return PAYMENT_TERM_60_DAYS;
        }
        if (paymentDueDays == 90) {
            return PAYMENT_TERM_90_DAYS;
        }
        throw new IllegalArgumentException("Unsupported payment due offset: %d days".formatted(paymentDueDays));
    }
}
