package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalRecipientPartnerAddressMapperTest {

    private final ExternalRecipientPartnerAddressMapper mapperUnderTest = Mappers.getMapper(ExternalRecipientPartnerAddressMapper.class);

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @ParameterizedTest
    @CsvSource({"de, ch, DE, CH", "fr, FR, FR, FR", "it, li, IT, LI", "en, DE, EN, DE"})
    void givenStoredRecipient_whenMappingAddress_thenRetainAddressAndUppercaseIsoCodes(
            final String language, final String country, final String expectedLanguage, final String expectedCountry) {
        final var recipient = ExternalInvoiceRecipient.createNew(
                "École Muster", "Bahnhofstrasse", "12a", "Bern", "03003", country, language);

        final var address = mapperUnderTest.toPartnerAddress(recipient, "1");

        assertThat(address.getAddrNo()).isEqualTo("1");
        assertThat(address.getName()).isEqualTo("École Muster");
        assertThat(address.getStreet()).isEqualTo("Bahnhofstrasse");
        assertThat(address.getHouseNo()).isEqualTo("12a");
        assertThat(address.getCity()).isEqualTo("Bern");
        assertThat(address.getPostlCod1()).isEqualTo("03003");
        assertThat(address.getLanguIso()).isEqualTo(expectedLanguage);
        assertThat(address.getCountryIso()).isEqualTo(expectedCountry);
    }
}
