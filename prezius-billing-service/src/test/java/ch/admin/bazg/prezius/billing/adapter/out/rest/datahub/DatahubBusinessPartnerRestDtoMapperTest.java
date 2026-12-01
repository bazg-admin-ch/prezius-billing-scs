package ch.admin.bazg.prezius.billing.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.valueobjects.ControlOfficeGroup;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {DatahubBusinessPartnerRestDtoMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class DatahubBusinessPartnerRestDtoMapperTest {

    private final DatahubBusinessPartnerRestDtoMapper mapperUnderTest;

    private static final String EMK_CODE = "ZKH16";

    @Test
    void whenEmkGroupIsF_thenControlOfficeGroupIsBAZG() {
        DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "2",
                null,
                new CompanyRestDto("TestCompany", null),
                new AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "language",
                List.of(new RoleRestDto(EMK_CODE, EMK_CODE, "F"))
        );
        BusinessPartner businessPartner = mapperUnderTest.toModel(new DatahubBusinessPartnerRestDtoMapper.Input(businessPartnerRestDto, EMK_CODE));
        assertThat(businessPartner.getControlOfficeGroup()).isEqualTo(ControlOfficeGroup.BAZG);
        assertThat(businessPartner.getId()).isEqualTo("testId");
        assertThat(businessPartner.getName()).isEqualTo("TestCompany");
        assertThat(businessPartner.getAddressStreet()).isEqualTo("street");
        assertThat(businessPartner.getAddressNumber()).isEqualTo("number");
        assertThat(businessPartner.getAddressZipCode()).isEqualTo("zip");
        assertThat(businessPartner.getAddressCity()).isEqualTo("city");
        assertThat(businessPartner.getAddressCountry()).isEqualTo("country");
        assertThat(businessPartner.getPhoneNumber()).isEqualTo("phoneNumber");
        assertThat(businessPartner.getEmail()).isEqualTo("email");
        assertThat(businessPartner.getCorrespondenceLanguage()).isEqualTo("language");
    }

    @Test
    void whenEmkGroupIsN_thenControlOfficeGroupIsNE() {
        DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "2",
                null,
                new CompanyRestDto("TestCompany", null),
                new AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "language",
                List.of(new RoleRestDto(EMK_CODE, EMK_CODE, "N"))
        );
        BusinessPartner businessPartner = mapperUnderTest.toModel(new DatahubBusinessPartnerRestDtoMapper.Input(businessPartnerRestDto, EMK_CODE));
        assertThat(businessPartner.getControlOfficeGroup()).isEqualTo(ControlOfficeGroup.NE);
        assertThat(businessPartner.getId()).isEqualTo("testId");
        assertThat(businessPartner.getName()).isEqualTo("TestCompany");
        assertThat(businessPartner.getAddressStreet()).isEqualTo("street");
        assertThat(businessPartner.getAddressNumber()).isEqualTo("number");
        assertThat(businessPartner.getAddressZipCode()).isEqualTo("zip");
        assertThat(businessPartner.getAddressCity()).isEqualTo("city");
        assertThat(businessPartner.getAddressCountry()).isEqualTo("country");
        assertThat(businessPartner.getPhoneNumber()).isEqualTo("phoneNumber");
        assertThat(businessPartner.getEmail()).isEqualTo("email");
        assertThat(businessPartner.getCorrespondenceLanguage()).isEqualTo("language");
    }

    @Test
    void whenEmkGroupIsNotFNorN_thenControlOfficeGroupIsBOTH() {
        DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "2",
                null,
                new CompanyRestDto("TestCompany", null),
                new AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "language",
                List.of(new RoleRestDto(EMK_CODE, EMK_CODE, "B"))
        );
        BusinessPartner businessPartner = mapperUnderTest.toModel(new DatahubBusinessPartnerRestDtoMapper.Input(businessPartnerRestDto, EMK_CODE));
        assertThat(businessPartner.getControlOfficeGroup()).isEqualTo(ControlOfficeGroup.BOTH);
        assertThat(businessPartner.getId()).isEqualTo("testId");
        assertThat(businessPartner.getName()).isEqualTo("TestCompany");
        assertThat(businessPartner.getAddressStreet()).isEqualTo("street");
        assertThat(businessPartner.getAddressNumber()).isEqualTo("number");
        assertThat(businessPartner.getAddressZipCode()).isEqualTo("zip");
        assertThat(businessPartner.getAddressCity()).isEqualTo("city");
        assertThat(businessPartner.getAddressCountry()).isEqualTo("country");
        assertThat(businessPartner.getPhoneNumber()).isEqualTo("phoneNumber");
        assertThat(businessPartner.getEmail()).isEqualTo("email");
        assertThat(businessPartner.getCorrespondenceLanguage()).isEqualTo("language");
    }

    @Test
    void whenBusinessPartnerTypeIs1_thenGetNameFromPerson() {
        DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "1",
                new PersonRestDto("first", "last"),
                null,
                new AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "language",
                List.of(new RoleRestDto(EMK_CODE, EMK_CODE, "B"))
        );
        BusinessPartner businessPartner = mapperUnderTest.toModel(new DatahubBusinessPartnerRestDtoMapper.Input(businessPartnerRestDto, EMK_CODE));
        assertThat(businessPartner.getControlOfficeGroup()).isEqualTo(ControlOfficeGroup.BOTH);
        assertThat(businessPartner.getId()).isEqualTo("testId");
        assertThat(businessPartner.getName()).isEqualTo("first last");
        assertThat(businessPartner.getAddressStreet()).isEqualTo("street");
        assertThat(businessPartner.getAddressNumber()).isEqualTo("number");
        assertThat(businessPartner.getAddressZipCode()).isEqualTo("zip");
        assertThat(businessPartner.getAddressCity()).isEqualTo("city");
        assertThat(businessPartner.getAddressCountry()).isEqualTo("country");
        assertThat(businessPartner.getPhoneNumber()).isEqualTo("phoneNumber");
        assertThat(businessPartner.getEmail()).isEqualTo("email");
        assertThat(businessPartner.getCorrespondenceLanguage()).isEqualTo("language");
    }

    @Test
    void whenBusinessPartnerTypeIs1ButPersonIsNull_thenSetNameToEmpty() {
        DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "1",
                null,
                null,
                new AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "language",
                List.of(new RoleRestDto(EMK_CODE, EMK_CODE, "B"))
        );
        BusinessPartner businessPartner = mapperUnderTest.toModel(new DatahubBusinessPartnerRestDtoMapper.Input(businessPartnerRestDto, EMK_CODE));
        assertThat(businessPartner.getControlOfficeGroup()).isEqualTo(ControlOfficeGroup.BOTH);
        assertThat(businessPartner.getName()).isEmpty();
        assertThat(businessPartner.getAddressStreet()).isEqualTo("street");
        assertThat(businessPartner.getAddressNumber()).isEqualTo("number");
        assertThat(businessPartner.getAddressZipCode()).isEqualTo("zip");
        assertThat(businessPartner.getAddressCity()).isEqualTo("city");
        assertThat(businessPartner.getAddressCountry()).isEqualTo("country");
        assertThat(businessPartner.getPhoneNumber()).isEqualTo("phoneNumber");
        assertThat(businessPartner.getEmail()).isEqualTo("email");
        assertThat(businessPartner.getCorrespondenceLanguage()).isEqualTo("language");
    }

    @Test
    void whenBusinessPartnerTypeIs2ButCompanyIsNull_thenSetNameToEmpty() {
        DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "2",
                null,
                null,
                new AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "language",
                List.of(new RoleRestDto(EMK_CODE, EMK_CODE, "B"))
        );
        BusinessPartner businessPartner = mapperUnderTest.toModel(new DatahubBusinessPartnerRestDtoMapper.Input(businessPartnerRestDto, EMK_CODE));
        assertThat(businessPartner.getControlOfficeGroup()).isEqualTo(ControlOfficeGroup.BOTH);
        assertThat(businessPartner.getName()).isEmpty();
        assertThat(businessPartner.getAddressStreet()).isEqualTo("street");
        assertThat(businessPartner.getAddressNumber()).isEqualTo("number");
        assertThat(businessPartner.getAddressZipCode()).isEqualTo("zip");
        assertThat(businessPartner.getAddressCity()).isEqualTo("city");
        assertThat(businessPartner.getAddressCountry()).isEqualTo("country");
        assertThat(businessPartner.getPhoneNumber()).isEqualTo("phoneNumber");
        assertThat(businessPartner.getEmail()).isEqualTo("email");
        assertThat(businessPartner.getCorrespondenceLanguage()).isEqualTo("language");
    }
}
