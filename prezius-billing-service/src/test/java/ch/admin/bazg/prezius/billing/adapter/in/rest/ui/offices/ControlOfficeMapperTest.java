package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.offices;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = {ControlOfficeMapperImpl.class})
class ControlOfficeMapperTest {

    @Autowired
    private ControlOfficeMapper mapper;

    @ParameterizedTest
    @EnumSource(ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice.class)
    void toDto_shouldMapAllDtoEnumValues(ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice dtoEnum) {
        final var domainEnum = ch.admin.bazg.prezius.common.domain.order.ControlOffice.valueOf(dtoEnum.name());
        final var result = mapper.toDto(domainEnum);
        assertThat(result).isEqualTo(dtoEnum);
    }

    @ParameterizedTest
    @EnumSource(ch.admin.bazg.prezius.common.domain.order.ControlOffice.class)
    void toDomain_shouldMapAllDomainEnumValues(ch.admin.bazg.prezius.common.domain.order.ControlOffice domainEnum) {
        final var dtoEnum = ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice.valueOf(domainEnum.name());
        final var result = mapper.toDomain(dtoEnum);
        assertThat(result).isEqualTo(domainEnum);
    }
}
