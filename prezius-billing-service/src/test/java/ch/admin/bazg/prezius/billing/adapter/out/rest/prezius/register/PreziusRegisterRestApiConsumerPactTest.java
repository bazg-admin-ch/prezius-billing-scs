package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.register;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bazg.prezius.billing.common.PactConsumerBaseTest;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationContext;
import ch.admin.bit.jeap.security.test.client.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.security.test.jws.JwsBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import java.time.LocalDate;
import java.util.UUID;

import static au.com.dius.pact.consumer.dsl.LambdaDsl.newJsonBody;
import static org.assertj.core.api.Assertions.assertThat;

@PactTestFor(pactVersion = PactSpecVersion.V4, providerName = "bazg-prezius-register-scs")
@SuppressWarnings({"ConstantConditions", "SpringJavaInjectionPointsAutowiringInspection"})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class PreziusRegisterRestApiConsumerPactTest extends PactConsumerBaseTest {

    private static final String PROVIDER = "bazg-prezius-register-scs";
    private static final String API_PATH = "/prezius-register";
    private static final UUID REGISTRATION_ID = UUID.fromString("c24b0d48-b159-4c8a-8b18-ede81cee3752");

    private final RegisterApiRestAdapter registerApiRestAdapter;
    private final MockJeapOAuth2RestClientBuilderFactory mockRestClientBuilderFactory;

    private String registrationReadToken;

    @BeforeEach
    void init(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        final SemanticApplicationRole semanticApplicationRoleRegistrationRead = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("registration")
                .operation("read")
                .build();

        this.registrationReadToken = jwsBuilderFactory.createValidForFixedLongPeriodBuilder("prezius-client", JeapAuthenticationContext.SYS)
                .withUserRoles(semanticApplicationRoleRegistrationRead)
                .build().serialize();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    V4Pact getById(final PactBuilder builder) {
        final String path = API_PATH + "/public-api/registrations/" + REGISTRATION_ID;

        return builder
                .given("A markRegistration with id c24b0d48-b159-4c8a-8b18-ede81cee3752 is present")
                .expectsToReceiveHttpInteraction("A GET request to " + path, httpInteractionBuilder -> httpInteractionBuilder
                        .withRequest(httpRequestBuilder -> httpRequestBuilder
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + registrationReadToken)
                                .method(HttpMethod.GET.name())
                                .path(path))
                        .willRespondWith(httpResponseBuilder -> httpResponseBuilder
                                .status(200)
                                .header("content-type", "application/json")
                                .body(newJsonBody(body -> body
                                        .uuid("id", REGISTRATION_ID)
                                        .stringType("businessId", "PMRM-000368")
                                        .stringType("detailType", MarkType.RESPONSIBILITY_MARK.name())
                                        .stringType("status", "ACTIVE")
                                        .stringType("businessPartnerId", "BP6575")
                                        .date("appliedOn", "yyyy-MM-dd", LocalDate.of(2025, 6, 1))
                                        .date("registeredOn", "yyyy-MM-dd", LocalDate.of(2025, 7, 2))
                                        .date("expiresOn", "yyyy-MM-dd", LocalDate.of(2026, 9, 4))
                                ).build())
                        )
                )
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getById")
    void givenRegistrationExists_whenGetById_thenReturnMappedRegistration() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(registrationReadToken);

        final var output = registerApiRestAdapter.getById(REGISTRATION_ID);

        assertThat(output).isNotNull();
        assertThat(output.registrationId()).isEqualTo(REGISTRATION_ID);
        assertThat(output.active()).isTrue();
        assertThat(output.businessId()).isEqualTo("PMRM-000368");
        assertThat(output.businessPartnerId()).isEqualTo("BP6575");
        assertThat(output.registrationDetailType()).isEqualTo(MarkType.RESPONSIBILITY_MARK);
        assertThat(output.appliedOn()).isEqualTo(LocalDate.of(2025, 6, 1));
        assertThat(output.registeredOn()).isEqualTo(LocalDate.of(2025, 7, 2));
        assertThat(output.expiresOn()).isEqualTo(LocalDate.of(2026, 9, 4));
    }
}
