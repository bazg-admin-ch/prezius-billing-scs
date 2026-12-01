package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusRegistrationSurveillanceDueEvent;
import ch.admin.bazg.prezius.RegistrationReference;
import ch.admin.bazg.prezius.SurveillanceRegistration;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForRegistrationUseCase;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusRegistrationSurveillanceDueEventAdapter {

    private final CreateInvoiceItemForRegistrationUseCase createInvoiceItemForRegistrationUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusRegistrationSurveillanceDueEvent event) {
        final RegistrationReference registrationReference = event.getReferences().getRegistrationReference();
        final UUID registrationId = UUID.fromString(registrationReference.getRegistrationId());
        final String registrationBusinessId = registrationReference.getRegistrationBusinessId();
        final RegistrationDetailType registrationDetailType = RegistrationDetailType.fromName(registrationReference.getSubtype().name());
        final String businessPartnerId = event.getReferences().getBusinessPartnerReference().getBusinessPartnerId();
        final List<CreateInvoiceItemForRegistrationUseCase.RegistrationReference> businessPartnerRegistrationsReferences =
                toRegistrationReferences(event.getPayload().getBusinessPartnerRegistrations());

        createInvoiceItemForRegistrationUseCase.process(new CreateInvoiceItemForRegistrationUseCase.Input(
                registrationId,
                registrationBusinessId,
                registrationDetailType,
                businessPartnerId,
                businessPartnerRegistrationsReferences
        ));
    }

    private List<CreateInvoiceItemForRegistrationUseCase.RegistrationReference> toRegistrationReferences(
            final List<SurveillanceRegistration> businessPartnerRegistrations) {
        return businessPartnerRegistrations.stream()
                .map(registration -> new CreateInvoiceItemForRegistrationUseCase.RegistrationReference(
                        UUID.fromString(registration.getRegistrationId()),
                        RegistrationDetailType.fromName(registration.getDetailType().name())))
                .toList();
    }
}
