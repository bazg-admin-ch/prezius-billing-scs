package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.register;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetRegistrationPort;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.register.publicapi.client.model.GetRegistrationPublicResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.HashMap;
import java.util.Map;

@Mapper(componentModel = "spring")
interface GetRegistrationResponseMapper {

    @Mapping(source = "id", target = "registrationId")
    @Mapping(source = "status", target = "active")
    @Mapping(source = "detailType", target = "registrationDetailType", qualifiedByName = "toRegistrationDetailType")
    GetRegistrationPort.Output toOutput(GetRegistrationPublicResponseDto responseDto);

    default boolean toActive(final GetRegistrationPublicResponseDto.StatusEnum statusEnum) {
        return GetRegistrationPublicResponseDto.StatusEnum.ACTIVE.equals(statusEnum);
    }

    @Named("toRegistrationDetailType")
    default RegistrationDetailType toRegistrationDetailType(final ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType type) {
        return RegistrationDetailTypeResolver.fromExternal(type);
    }

    final class RegistrationDetailTypeResolver {
        private static final Map<String, RegistrationDetailType> BY_NAME = new HashMap<>();

        static {
            for (final MarkType v : MarkType.values()) BY_NAME.put(v.name(), v);
            for (final LicenceType v : LicenceType.values()) BY_NAME.put(v.name(), v);
            for (final AgreementType v : AgreementType.values()) BY_NAME.put(v.name(), v);
        }

        private RegistrationDetailTypeResolver() {
        }

        static RegistrationDetailType fromExternal(final ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType type) {
            if (type == null) {
                return null;
            }
            final RegistrationDetailType resolved = BY_NAME.get(type.name());
            if (resolved == null) {
                throw new IllegalArgumentException("Unknown RegistrationDetailType enum name: " + type.name());
            }
            return resolved;
        }
    }
}
