package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForApplicationUseCase;
import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusApplicationAcceptedEventAdapter {

    private final CreateInvoiceItemForApplicationUseCase createInvoiceItemForApplicationUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusApplicationAcceptedEvent event) {
        final UUID applicationId = UUID.fromString(event.getReferences().getApplicationReference().getApplicationId());
        final String applicationBusinessId = event.getReferences().getApplicationReference().getApplicationBusinessId();
        final RegistrationDetailType registrationDetailType = RegistrationDetailType.fromName(event.getReferences().getApplicationReference().getRegistrationDetailType().name());
        final ApplicationType applicationType = resolveApplicationType(event);
        final String businessPartnerId = event.getReferences().getBusinessPartnerReference().getBusinessPartnerId();
        createInvoiceItemForApplicationUseCase.process(new CreateInvoiceItemForApplicationUseCase.Input(
                applicationId,
                applicationBusinessId,
                registrationDetailType,
                applicationType,
                businessPartnerId
        ));
    }

    /**
     * Resolves the applicationType from the event. Returns NEW_REGISTRATION as a backward-compatible default
     * when the field is absent (v1.0.0 events where applicationType was not yet part of the schema).
     */
    private ApplicationType resolveApplicationType(final PreziusApplicationAcceptedEvent event) {
        final var eventApplicationType = event.getReferences().getApplicationReference().getApplicationType();
        if (eventApplicationType == null) {
            return ApplicationType.NEW_REGISTRATION;
        }
        return ApplicationType.valueOf(eventApplicationType.name());
    }
}

