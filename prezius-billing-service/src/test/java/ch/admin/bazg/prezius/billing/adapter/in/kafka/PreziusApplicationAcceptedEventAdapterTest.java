package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForApplicationUseCase;
import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationAcceptedReference;
import ch.admin.bazg.prezius.event.application.accepted.v1.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEventReferences;
import ch.admin.bazg.prezius.event.application.accepted.v1.RegistrationDetailType;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreziusApplicationAcceptedEventAdapterTest {

    @InjectMocks
    private PreziusApplicationAcceptedEventAdapter adapterUnderTest;

    @Mock
    private CreateInvoiceItemForApplicationUseCase createInvoiceItemForApplicationUseCase;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenRegistrationDetailTypeIsMark_thenCallUseCaseWithCorrectParameters() {
        final var applicationId = UUID.randomUUID();
        final var applicationBusinessId = "A_345";
        final var businessPartnerId = "BP_123";
        final var event = mockEvent(applicationId, applicationBusinessId, RegistrationDetailType.RESPONSIBILITY_MARK,
                ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType.NEW_REGISTRATION, businessPartnerId);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForApplicationUseCase).process(new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                MarkType.RESPONSIBILITY_MARK,
                ApplicationType.NEW_REGISTRATION,
                businessPartnerId
        ));
    }

    @Test
    void whenRegistrationDetailTypeIsLicence_thenCallUseCaseWithCorrectParameters() {
        final var applicationId = UUID.randomUUID();
        final var applicationBusinessId = "A_345";
        final var businessPartnerId = "BP_123";
        final var event = mockEvent(applicationId, applicationBusinessId, RegistrationDetailType.INDIVIDUAL_MELTERS_LICENCE,
                ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType.NEW_REGISTRATION, businessPartnerId);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForApplicationUseCase).process(new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                ApplicationType.NEW_REGISTRATION,
                businessPartnerId
        ));
    }

    @Test
    void whenRegistrationDetailTypeIsAgreement_thenCallUseCaseWithCorrectParameters() {
        final var applicationId = UUID.randomUUID();
        final var applicationBusinessId = "A_345";
        final var businessPartnerId = "BP_123";
        final var event = mockEvent(applicationId, applicationBusinessId, RegistrationDetailType.AGREEMENT_TYPE_ONE,
                ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType.NEW_REGISTRATION, businessPartnerId);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForApplicationUseCase).process(new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                AgreementType.AGREEMENT_TYPE_ONE,
                ApplicationType.NEW_REGISTRATION,
                businessPartnerId
        ));
    }

    @Test
    void whenApplicationTypeIsRenewal_thenCallUseCaseWithRenewalApplicationType() {
        final var applicationId = UUID.randomUUID();
        final var applicationBusinessId = "A_500";
        final var businessPartnerId = "BP_200";
        final var event = mockEvent(applicationId, applicationBusinessId, RegistrationDetailType.RESPONSIBILITY_MARK,
                ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType.RENEWAL, businessPartnerId);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForApplicationUseCase).process(new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                MarkType.RESPONSIBILITY_MARK,
                ApplicationType.RENEWAL,
                businessPartnerId
        ));
    }

    @Test
    void whenApplicationTypeIsDeletion_thenCallUseCaseWithDeletionApplicationType() {
        final var applicationId = UUID.randomUUID();
        final var applicationBusinessId = "A_501";
        final var businessPartnerId = "BP_201";
        final var event = mockEvent(applicationId, applicationBusinessId, RegistrationDetailType.RESPONSIBILITY_MARK,
                ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType.DELETION, businessPartnerId);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForApplicationUseCase).process(new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                MarkType.RESPONSIBILITY_MARK,
                ApplicationType.DELETION,
                businessPartnerId
        ));
    }

    @Test
    void whenApplicationTypeIsNull_v100EventCompat_thenDefaultToNewRegistration() {
        final var applicationId = UUID.randomUUID();
        final var applicationBusinessId = "A_100";
        final var businessPartnerId = "BP_100";
        final var event = mockEvent(applicationId, applicationBusinessId, RegistrationDetailType.RESPONSIBILITY_MARK, null, businessPartnerId);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForApplicationUseCase).process(new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                MarkType.RESPONSIBILITY_MARK,
                ApplicationType.NEW_REGISTRATION,
                businessPartnerId
        ));
    }

    private PreziusApplicationAcceptedEvent mockEvent(final UUID applicationId, final String applicationBusinessId,
                                                      final RegistrationDetailType registrationDetailType,
                                                      final ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType applicationType,
                                                      final String businessPartnerId) {
        final PreziusApplicationAcceptedEvent event = mock();
        final PreziusApplicationAcceptedEventReferences references = mock();
        final ApplicationAcceptedReference applicationAcceptedReference = ApplicationAcceptedReference
                .newBuilder()
                .setApplicationId(applicationId.toString())
                .setApplicationBusinessId(applicationBusinessId)
                .setRegistrationDetailType(registrationDetailType)
                .setApplicationType(applicationType)
                .build();
        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference
                .newBuilder()
                .setBusinessPartnerId(businessPartnerId)
                .build();
        when(event.getReferences()).thenReturn(references);
        when(references.getApplicationReference()).thenReturn(applicationAcceptedReference);
        when(references.getBusinessPartnerReference()).thenReturn(businessPartnerReference);
        return event;
    }

}
