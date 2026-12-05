package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PartnerAddress;
import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Locale;

@Mapper
interface ExternalRecipientPartnerAddressMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "addrNo", source = "addressLink")
    @Mapping(target = "name", source = "recipient.name")
    @Mapping(target = "street", source = "recipient.addressStreet")
    @Mapping(target = "houseNo", source = "recipient.addressNumber")
    @Mapping(target = "postlCod1", source = "recipient.addressZipCode")
    @Mapping(target = "city", source = "recipient.addressCity")
    @Mapping(target = "languIso", source = "recipient.correspondenceLanguage", qualifiedByName = "uppercaseIso")
    @Mapping(target = "countryIso", source = "recipient.addressCountry", qualifiedByName = "uppercaseIso")
    PartnerAddress toPartnerAddress(ExternalInvoiceRecipient recipient, String addressLink);

    @Named("uppercaseIso")
    default String uppercaseIso(final String value) {
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }
}
