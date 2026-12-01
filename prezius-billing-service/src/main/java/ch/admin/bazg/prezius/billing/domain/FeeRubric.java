package ch.admin.bazg.prezius.billing.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum FeeRubric {

    HALLMARKING("531000409", false, "EMK Punzierungsgebühren"),
    ANALYSIS_AND_EXPERTISE_NO_VAT("531000740", false, "EMK Analyse-/Expert.-gebühr (exkl. MWSt)"),
    ANALYSIS_AND_EXPERTISE_WITH_VAT("531000891", true, "EMK Analyse-/Expert.-gebühr (inkl. MwSt)"),
    OTHER_SERVICES_NO_VAT("531002200", false, "EMK andere Leistungen (exkl. MwSt)"),
    OTHER_SERVICES_WITH_VAT("531002210", true, "EMK andere Leistungen (inkl. MwSt)"),
    SHIPPING_FEES_NO_VAT("531003660", false, "EMK Andere Gebühren (Versand exkl. MwSt)"),
    SHIPPING_FEES_WITH_VAT("531003700", true, "EMK Andere Gebühren (Versand inkl. MwSt)"),
    REGISTRATION_RENEWAL_MARK("531000670", false, "EMK Registr./Erneuerung VM/KVM (Marke)"),
    REGISTRATION_RENEWAL_MELTERS_LICENCE("531000672", false, "EMK Erteilung/Erneuerung Schmelzbew."),
    PROFESSIONAL_LICENSE_TRADER("531000677", false, "EMK Berufsausübungsbew.Handelsprüfer"),
    BANK_TRADE_FEES("531003330", false, "EMK Geb./Abgaben Handel Bank-EM"),
    PURCHASE_MELTING_GOODS("531003332", false, "EMK Geb./Abgaben Ankauf Schmelzgut"),
    COURSE_FEES("531002211", false, "EMK Kursgebühren"),
    IMPORT_EXPORT_CONTROL("531002230", false, "EMK Kontrollkosten Import/Export"),
    MARKET_SURVEILLANCE("531002231", false, "EMK Marktüberwachung");

    private final String materialNumber;
    private final boolean withVat;
    private final String description;
}
