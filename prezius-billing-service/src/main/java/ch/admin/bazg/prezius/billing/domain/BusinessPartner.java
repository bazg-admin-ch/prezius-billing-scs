package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.domain.valueobjects.ControlOfficeGroup;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@Getter
@Builder(toBuilder = true)
public class BusinessPartner implements InvoiceRecipient {

    @Id
    private String id;
    private String name;
    private String addressStreet;
    private String addressNumber;
    private String addressZipCode;
    private String addressCity;
    private String addressCountry;
    private String phoneNumber;
    private String email;
    private String correspondenceLanguage;
    @Enumerated(EnumType.STRING)
    private ControlOfficeGroup controlOfficeGroup;
}
