package ch.admin.bazg.prezius.billing.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.valueobjects.ControlOfficeGroup;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Optional;

@Mapper(componentModel = "spring")
abstract class DatahubBusinessPartnerRestDtoMapper {

    private static final String BP_PERSON_TYPE = "1";
    private static final String BP_COMPANY_TYPE = "2";

    @Mapping(source = ".", target = "controlOfficeGroup")
    @Mapping(source = "dto", target = "name", qualifiedByName = "toBusinessPartnerName")
    @Mapping(source = "dto.id", target = "id")
    @Mapping(source = "dto.address.street", target = "addressStreet")
    @Mapping(source = "dto.address.number", target = "addressNumber")
    @Mapping(source = "dto.address.zipCode", target = "addressZipCode")
    @Mapping(source = "dto.address.city", target = "addressCity")
    @Mapping(source = "dto.address.country", target = "addressCountry")
    @Mapping(source = "dto.phoneNumber", target = "phoneNumber")
    @Mapping(source = "dto.email", target = "email")
    @Mapping(source = "dto.correspondenceLanguage", target = "correspondenceLanguage")
    abstract BusinessPartner toModel(final Input input);

    protected ControlOfficeGroup toControlOfficeGroup(final Input input) {
        return Optional.ofNullable(input.dto.roles()).orElse(List.of())
                       .stream()
                       .filter(role -> role.businessId().equals(input.emkCode))
                       .map(RoleRestDto::emkGroup)
                       .map(this::emkGroupCodeToControlOfficeGroup)
                       .findFirst()
                       .orElse(ControlOfficeGroup.BOTH);
    }

    protected ControlOfficeGroup emkGroupCodeToControlOfficeGroup(final String emkGroup) {
        return switch (emkGroup) {
            case "F" -> ControlOfficeGroup.BAZG;
            case "N" -> ControlOfficeGroup.NE;
            default -> ControlOfficeGroup.BOTH;
        };
    }

    @Named("toBusinessPartnerName")
    protected String toBusinessPartnerName(final DatahubBusinessPartnerRestDto dto) {
        if (dto.businessPartnerType().equals(BP_PERSON_TYPE)) {
            return toName(dto.person());
        } else if (dto.businessPartnerType().equals(BP_COMPANY_TYPE)) {
            return toName(dto.company());
        } else {
            return "";
        }
    }

    protected String toName(final CompanyRestDto companyDto) {
        return Optional.ofNullable(companyDto)
                       .map(CompanyRestDto::name)
                       .orElse("");
    }

    protected String toName(final PersonRestDto personDto) {
        return Optional.ofNullable(personDto)
                       .map(dto -> "%s %s".formatted(personDto.firstName(), personDto.lastName()))
                       .orElse("");
    }

    record Input(DatahubBusinessPartnerRestDto dto, String emkCode) {
    }

}
