package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.valueobjects.ControlOfficeGroup;
import org.springframework.stereotype.Component;

import java.util.function.Function;

@Component
public class BusinessPartnerGenerator {

    public BusinessPartner generate() {
        return generate(null);
    }

    public BusinessPartner generate(final Function<BusinessPartner.BusinessPartnerBuilder, BusinessPartner.BusinessPartnerBuilder> decorator) {
        final var businessPartner = new BusinessPartner("1000123456",
                                                "My Company",
                                                "Rue du soleil",
                                                "17b",
                                                "1234",
                                                "Genève",
                                                "CH",
                                                "+410123456789",
                                                "mail@mail.com",
                                                "en",
                                                ControlOfficeGroup.BAZG);
        if (decorator != null) {
            return decorator.apply(businessPartner.toBuilder()).build();
        }
        return businessPartner;
    }

    public BusinessPartner generateWithPhoneNumber(String phoneNumber) {
        return new BusinessPartner("1000123456",
                "My Company",
                "Rue du soleil",
                "17b",
                "1234",
                "Genève",
                "CH",
                phoneNumber,
                "mail@mail.com",
                "en",
                ControlOfficeGroup.BAZG);
    }

    public BusinessPartner generateWithEmail(String email) {
        return new BusinessPartner("1000123456",
                "My Company",
                "Rue du soleil",
                "17b",
                "1234",
                "Genève",
                "CH",
                "+410123456789",
                email,
                "en",
                ControlOfficeGroup.BAZG);
    }
}
