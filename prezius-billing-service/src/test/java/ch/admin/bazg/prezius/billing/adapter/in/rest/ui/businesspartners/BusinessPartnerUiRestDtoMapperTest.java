package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.businesspartners;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


@ActiveProfiles("test")
@SpringBootTest(classes = {BusinessPartnerUiRestDtoMapperImpl.class})
class BusinessPartnerUiRestDtoMapperTest {

    @Autowired
    private BusinessPartnerUiRestDtoMapper mapperUnderTest;

    @Test
    void toDto_whenCalled_thenReturnMapped() {

        final var businessPartner = new BusinessPartner("id", "name", null, null,
                null, null, null, null, null, null, null);

        final var mapped = mapperUnderTest.toDto(businessPartner);

        assertThat(mapped.getId()).isEqualTo(businessPartner.getId());
        assertThat(mapped.getName()).isEqualTo(businessPartner.getName());
    }

    @Test
    void toDtoList_whenCalled_thenReturnMapped() {

        final var businessPartner = new BusinessPartner("id", "name", null, null,
                null, null, null, null, null, null, null);

        final var mapped = mapperUnderTest.toDtoList(List.of(businessPartner));

        assertThat(mapped.getFirst().getId()).isEqualTo(businessPartner.getId());
        assertThat(mapped.getFirst().getName()).isEqualTo(businessPartner.getName());
    }

}