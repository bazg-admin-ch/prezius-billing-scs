package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusRegistrationSurveillanceDueEvent;
import ch.admin.bazg.prezius.PreziusRegistrationSurveillanceDueEventPayload;
import ch.admin.bazg.prezius.PreziusRegistrationSurveillanceDueEventReferences;
import ch.admin.bazg.prezius.RegistrationReference;
import ch.admin.bazg.prezius.RegistrationSubtype;
import ch.admin.bazg.prezius.SurveillanceDueBusinessPartnerReference;
import ch.admin.bazg.prezius.SurveillanceRegistration;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForRegistrationUseCase;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreziusRegistrationSurveillanceDueEventAdapterTest {

    @InjectMocks
    private PreziusRegistrationSurveillanceDueEventAdapter adapterUnderTest;

    @Mock
    private CreateInvoiceItemForRegistrationUseCase createInvoiceItemForRegistrationUseCase;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenPurchaseRegistrationSurveillanceDue_thenCallUseCaseWithCorrectParameters() {
        final var registrationId = UUID.randomUUID();
        final var otherRegistrationId = UUID.randomUUID();
        final var registrationBusinessId = "PMRM-000368";
        final var businessPartnerId = "BP6575";

        final var event = mockEvent(
                registrationId, registrationBusinessId, RegistrationSubtype.PURCHASE_REGISTRATION, businessPartnerId,
                List.of(new SurveillanceRegistrationDto(registrationId.toString(), RegistrationSubtype.PURCHASE_REGISTRATION),
                        new SurveillanceRegistrationDto(otherRegistrationId.toString(), RegistrationSubtype.RESPONSIBILITY_MARK))
        );

        adapterUnderTest.process(event);

        verify(createInvoiceItemForRegistrationUseCase).process(new CreateInvoiceItemForRegistrationUseCase.Input(
                registrationId,
                registrationBusinessId,
                LicenceType.PURCHASE_REGISTRATION,
                businessPartnerId,
                List.of(
                        new CreateInvoiceItemForRegistrationUseCase.RegistrationReference(registrationId, LicenceType.PURCHASE_REGISTRATION),
                        new CreateInvoiceItemForRegistrationUseCase.RegistrationReference(otherRegistrationId, MarkType.RESPONSIBILITY_MARK)
                )
        ));
    }

    @ParameterizedTest
    @EnumSource(RegistrationSubtype.class)
    void whenSurveillanceDue_thenAllRegistrationSubtypesAreConsumedCorrectly(final RegistrationSubtype subtype) {
        final var registrationId = UUID.randomUUID();
        final var registrationBusinessId = "PMRM-000368";
        final var businessPartnerId = "BP6575";
        final RegistrationDetailType expectedDetailType = RegistrationDetailType.fromName(subtype.name());

        final var event = mockEvent(
                registrationId, registrationBusinessId, subtype, businessPartnerId,
                List.of(new SurveillanceRegistrationDto(registrationId.toString(), subtype))
        );

        adapterUnderTest.process(event);

        verify(createInvoiceItemForRegistrationUseCase).process(new CreateInvoiceItemForRegistrationUseCase.Input(
                registrationId,
                registrationBusinessId,
                expectedDetailType,
                businessPartnerId,
                List.of(new CreateInvoiceItemForRegistrationUseCase.RegistrationReference(registrationId, expectedDetailType))
        ));
    }

    private record SurveillanceRegistrationDto(String registrationId, RegistrationSubtype detailType) {
    }

    private PreziusRegistrationSurveillanceDueEvent mockEvent(final UUID registrationId, final String registrationBusinessId,
                                                              final RegistrationSubtype subtype, final String businessPartnerId,
                                                              final List<SurveillanceRegistrationDto> businessPartnerRegistrations) {
        final PreziusRegistrationSurveillanceDueEvent event = mock();
        final PreziusRegistrationSurveillanceDueEventReferences references = mock();
        final RegistrationReference registrationReference = RegistrationReference.newBuilder()
                .setRegistrationId(registrationId.toString())
                .setRegistrationBusinessId(registrationBusinessId)
                .setSubtype(subtype)
                .build();
        final SurveillanceDueBusinessPartnerReference businessPartnerReference = SurveillanceDueBusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(businessPartnerId)
                .build();
        final PreziusRegistrationSurveillanceDueEventPayload payload = PreziusRegistrationSurveillanceDueEventPayload.newBuilder()
                .setBusinessPartnerRegistrations(businessPartnerRegistrations.stream()
                        .map(dto -> SurveillanceRegistration.newBuilder()
                                .setRegistrationId(dto.registrationId())
                                .setDetailType(dto.detailType())
                                .build())
                        .toList())
                .build();

        when(event.getReferences()).thenReturn(references);
        when(references.getRegistrationReference()).thenReturn(registrationReference);
        when(references.getBusinessPartnerReference()).thenReturn(businessPartnerReference);
        when(event.getPayload()).thenReturn(payload);
        return event;
    }
}
