package ch.admin.bazg.prezius.billing.adapter.out.rest.datahub;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonArray;
import au.com.dius.pact.consumer.junit.MockServerConfig;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.billing.common.PactConsumerBaseTest;
import ch.admin.bit.jeap.messaging.transactionaloutbox.messaging.OutboxMessagingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.OutboxConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import ch.admin.bit.jeap.messaging.transactionaloutbox.scheduling.OutboxSchedulingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.transaction.OutboxTransactionConfig;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationContext;
import ch.admin.bit.jeap.security.test.client.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.security.test.jws.JwsBuilderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * This test class specifies this consumer's pact (contracts) for its provider and checks that the consumer can interact successfully with a provider that complies to that pact
 * (consumer tests).
 */

@SpringBootTest
@ExtendWith(PactConsumerTestExt.class)
@MockServerConfig(hostInterface = "localhost", port = "9999")
@EnableAutoConfiguration(exclude = {
        OutboxSchedulingConfig.class,
        OutboxTransactionConfig.class,
        OutboxMessagingConfig.class,
        OutboxConfig.class
})
@PactTestFor(pactVersion = PactSpecVersion.V4)
@SuppressWarnings({"ConstantConditions", "SpringJavaInjectionPointsAutowiringInspection"}) final class DatahubBusinessPartnerPactConsumerTest extends PactConsumerBaseTest {

    private static final String PROVIDER = "bazg-datahub-businesspartner-service";
    private static final String API_PATH = "/api/v4/businesspartner";
    private final String bpPersonId = "1000037814";
    private final String bpCompanyId = "1000037840";
    @MockitoBean
    TransactionalOutbox transactionalOutbox;
    @MockitoBean
    StoreBusinessPartnersPort storeBusinessPartnersPort;
    @MockitoBean
    private GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    @Autowired
    private MockJeapOAuth2RestClientBuilderFactory mockRestClientBuilderFactory;
    @Autowired
    private DataHubBusinessPartnerRestApiAdapter dataHubBusinessPartnerRestApiAdapter;
    private String datahubToken;

    @BeforeEach
    void init(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        // We prepare access tokens with different authorizations to be used in the consumer tests
        datahubToken = jwsBuilderFactory
                .createValidForFixedLongPeriodBuilder("prezius-client", JeapAuthenticationContext.SYS)
                .withUserRoles("DATAHUB_BUSINESSPARTNER_READ")
                .build()
                .serialize();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    @SuppressWarnings("unused")
    public V4Pact getBpByIdForPersonType(final PactBuilder builder) {
        final String path = API_PATH + "/";
        return builder.
                given("the person businesspartner 'John Doe' with bpId ${businesspartner-id} exists", "businesspartner-id", bpPersonId).
                expectsToReceiveHttpInteraction("A POST request to " + path, httpInteractionBuilder -> httpInteractionBuilder.
                        withRequest(httpRequestBuilder -> httpRequestBuilder.
                                headers(HttpHeaders.AUTHORIZATION, "Bearer " + datahubToken).
                                headers("Content-Type", "application/json").
                                method(HttpMethod.POST.name()).
                                path(path).
                                queryParameter("withRoles", "true").
                                body(new PactDslJsonArray().stringValue(bpPersonId).asArray())).
                        willRespondWith(httpResponseBuilder -> httpResponseBuilder.
                                status(HttpStatus.OK.value()).
                                header("Content-Type", "application/json").
                                body(new PactDslJsonArray()
                                        .object()
                                        .stringType("businessPartnerType", "1")
                                        .stringType("id", bpPersonId)
                                        .object("person")
                                        .stringType("firstName", "John")
                                        .stringType("lastName", "Doe")
                                        .closeObject()
                                        .closeObject()
                                        .asArray()))).
                toPact();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    @SuppressWarnings("unused")
    public V4Pact getBpByIdForCompanyType(final PactBuilder builder) {
        final String path = API_PATH + "/";
        return builder.
                given("the company businesspartner 'DemoCompany' with bpId ${businesspartner-id} exists", "businesspartner-id", bpCompanyId).
                expectsToReceiveHttpInteraction("A POST request to " + path, httpInteractionBuilder -> httpInteractionBuilder.
                        withRequest(httpRequestBuilder -> httpRequestBuilder.
                                headers(HttpHeaders.AUTHORIZATION, "Bearer " + datahubToken).
                                headers("Content-Type", "application/json").
                                method(HttpMethod.POST.name()).
                                path(path).
                                queryParameter("withRoles", "true").
                                body(new PactDslJsonArray().stringType(bpCompanyId).asArray())).
                        willRespondWith(httpResponseBuilder -> httpResponseBuilder.
                                status(HttpStatus.OK.value()).
                                header("Content-Type", "application/json").
                                body(new PactDslJsonArray()
                                        .object()
                                        .stringType("businessPartnerType", "2")
                                        .stringType("id", bpCompanyId)
                                        .object("company")
                                        .stringType("name", "DemoCompany")
                                        .closeObject()
                                        .closeObject()
                                        .asArray()))).
                toPact();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    @SuppressWarnings("unused")
    public V4Pact getAllWithRole(final PactBuilder builder) {
        final String path = API_PATH + "/with-role/ZKH16";

        return builder.
                given("the list of only one company businesspartner with role ZKH16").
                expectsToReceiveHttpInteraction("A GET request to " + path, httpInteractionBuilder -> httpInteractionBuilder.
                        withRequest(httpRequestBuilder -> httpRequestBuilder.
                                headers(HttpHeaders.AUTHORIZATION, "Bearer " + datahubToken).
                                method(HttpMethod.GET.name()).
                                path(path)).
                        willRespondWith(httpResponseBuilder -> httpResponseBuilder.
                                status(HttpStatus.OK.value()).
                                header("Content-Type", "application/json").
                                body(new PactDslJsonArray()
                                        .object()
                                        .stringType("businessPartnerType", "2")
                                        .stringType("id", bpCompanyId)
                                        .object("company")
                                        .stringType("name", "DemoCompany")
                                        .closeObject()
                                        .array("roles")
                                        .object()
                                        .stringType("technicalId", "ZKH16")
                                        .stringType("businessId", "ZKH16")
                                        .stringType("emkGroup", "B")
                                        .closeObject()
                                        .closeArray()
                                        .closeObject()
                                        .asArray()))).
                toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getBpByIdForPersonType")
    void testBusinessPartnerForPersonType() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(datahubToken);
        assertThat(dataHubBusinessPartnerRestApiAdapter.getById(bpPersonId)).isEmpty();
    }

    @Test
    @PactTestFor(pactMethod = "getBpByIdForCompanyType")
    void testBusinessPartnerForCompanyType() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(datahubToken);
        assertThat(dataHubBusinessPartnerRestApiAdapter.getById(bpCompanyId)).isEmpty();
    }

    @Test
    @PactTestFor(pactMethod = "getAllWithRole")
    void testBusinessPartnerWithRole() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(datahubToken);
        assertThat(dataHubBusinessPartnerRestApiAdapter.getAll()).isNotEmpty();
    }
}
