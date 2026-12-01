package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.register;

import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.register.publicapi.client.model.GetRegistrationPublicResponseDto;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {GetRegistrationResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetRegistrationResponseMapperTest {

    private final GetRegistrationResponseMapper mapperUnderTest;

    @ParameterizedTest(name = "toOutput maps detailType={0} correctly")
    @MethodSource("detailTypeCases")
    void givenResponseDto_whenToOutput_thenMapAllFields(
            final ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType externalDetailType,
            final RegistrationDetailType expectedDomainDetailType) {
        // given
        final UUID id = UUID.fromString("c24b0d48-b159-4c8a-8b18-ede81cee3752");
        final LocalDate appliedOn = LocalDate.of(2025, 6, 1);
        final LocalDate registeredOn = LocalDate.of(2025, 7, 2);
        final LocalDate expiresOn = LocalDate.of(2026, 9, 4);

        final var dto = new GetRegistrationPublicResponseDto()
                .id(id)
                .businessId("PMRM-000368")
                .detailType(externalDetailType)
                .status(GetRegistrationPublicResponseDto.StatusEnum.ACTIVE)
                .businessPartnerId("BP6575")
                .appliedOn(appliedOn)
                .registeredOn(registeredOn)
                .expiresOn(expiresOn);

        // when
        final var output = mapperUnderTest.toOutput(dto);

        // then
        assertThat(output).isNotNull();
        assertThat(output.registrationId()).isEqualTo(id);
        assertThat(output.active()).isTrue();
        assertThat(output.businessId()).isEqualTo("PMRM-000368");
        assertThat(output.businessPartnerId()).isEqualTo("BP6575");
        assertThat(output.registrationDetailType()).isEqualTo(expectedDomainDetailType);
        assertThat(output.appliedOn()).isEqualTo(appliedOn);
        assertThat(output.registeredOn()).isEqualTo(registeredOn);
        assertThat(output.expiresOn()).isEqualTo(expiresOn);
    }

    @ParameterizedTest(name = "toOutput maps status={0} to active={1}")
    @MethodSource("statusCases")
    void givenResponseDto_whenToOutput_thenMapActiveFlag(
            final GetRegistrationPublicResponseDto.StatusEnum status,
            final boolean expectedActive) {
        // given
        final var dto = new GetRegistrationPublicResponseDto()
                .id(UUID.randomUUID())
                .businessId("PMRM-000368")
                .detailType(ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType.PURCHASE_REGISTRATION)
                .status(status)
                .businessPartnerId("BP6575");

        // when
        final var output = mapperUnderTest.toOutput(dto);

        // then
        assertThat(output.active()).isEqualTo(expectedActive);
    }

    private static Stream<Arguments> detailTypeCases() {
        return Stream.of(
                Arguments.of(
                        ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType.PURCHASE_REGISTRATION,
                        LicenceType.PURCHASE_REGISTRATION
                ),
                Arguments.of(
                        ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType.ASSAYER_LICENCE,
                        LicenceType.ASSAYER_LICENCE
                ),
                Arguments.of(
                        ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType.RESPONSIBILITY_MARK,
                        MarkType.RESPONSIBILITY_MARK
                ),
                Arguments.of(
                        null,
                        null
                )
        );
    }

    private static Stream<Arguments> statusCases() {
        return Stream.of(
                Arguments.of(GetRegistrationPublicResponseDto.StatusEnum.ACTIVE, true),
                Arguments.of(GetRegistrationPublicResponseDto.StatusEnum.INACTIVE, false)
        );
    }
}
