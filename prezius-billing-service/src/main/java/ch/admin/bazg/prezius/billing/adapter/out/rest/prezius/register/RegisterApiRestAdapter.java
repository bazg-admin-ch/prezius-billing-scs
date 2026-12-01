package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.register;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetRegistrationPort;
import ch.admin.bazg.prezius.register.publicapi.client.api.GetRegistrationPublicApiApi;
import lombok.RequiredArgsConstructor;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class RegisterApiRestAdapter implements GetRegistrationPort {

    private final GetRegistrationPublicApiApi getRegistrationPublicApiApi;
    private final GetRegistrationResponseMapper responseMapper;

    @Override
    @Retryable
    public Output getById(final UUID registrationId) {
        final var responseDto = getRegistrationPublicApiApi.getRegistrationById(registrationId);
        return responseMapper.toOutput(responseDto);
    }
}
