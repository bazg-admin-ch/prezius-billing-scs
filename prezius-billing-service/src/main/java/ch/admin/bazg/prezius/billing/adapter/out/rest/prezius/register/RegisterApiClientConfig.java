package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.register;

import ch.admin.bazg.prezius.register.publicapi.client.ApiClient;
import ch.admin.bazg.prezius.register.publicapi.client.api.GetRegistrationPublicApiApi;
import ch.admin.bit.jeap.security.restclient.JeapOAuth2RestClientBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
class RegisterApiClientConfig {

    private final JeapOAuth2RestClientBuilderFactory restClientBuilderFactory;
    private final RegisterApiRestProperties registerApiRestProperties;

    @Bean
    @Profile("!mock-restclient")
    ApiClient registerApiClient() {
        final String clientId = registerApiRestProperties.clientId();
        final String apiUrl = registerApiRestProperties.apiUrl();

        final var requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        final RestClient restClient = restClientBuilderFactory
                .createForClientRegistryId(clientId)
                .requestFactory(requestFactory)
                .build();
        final var apiClient = new ApiClient(restClient);
        apiClient.setBasePath(apiUrl);
        return apiClient;
    }

    @Bean
    public GetRegistrationPublicApiApi getRegistrationPublicApiApi() {
        return new GetRegistrationPublicApiApi(registerApiClient());
    }
}
