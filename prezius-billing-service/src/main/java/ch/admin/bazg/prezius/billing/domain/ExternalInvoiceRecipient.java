package ch.admin.bazg.prezius.billing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
@Getter
public class ExternalInvoiceRecipient implements InvoiceRecipient {

    @Column(name = "external_recipient_name")
    private String name;
    @Column(name = "external_recipient_address_street")
    private String addressStreet;
    @Column(name = "external_recipient_address_street_number")
    private String addressNumber;
    @Column(name = "external_recipient_city")
    private String addressCity;
    @Column(name = "external_recipient_zip_code")
    private String addressZipCode;
    @Column(name = "external_recipient_country")
    private String addressCountry;
    @Column(name = "external_recipient_correspondence_language")
    private String correspondenceLanguage;

    public static ExternalInvoiceRecipient createNew(final String name, final String addressStreet, final String addressNumber,
                                                     final String addressCity, final String addressZipCode, final String addressCountry,
                                                     final String correspondenceLanguage) {
        return new ExternalInvoiceRecipient(name, addressStreet, addressNumber, addressCity, addressZipCode, addressCountry, correspondenceLanguage);
    }

    @Override
    public String getId() {
        return null;
    }
}
