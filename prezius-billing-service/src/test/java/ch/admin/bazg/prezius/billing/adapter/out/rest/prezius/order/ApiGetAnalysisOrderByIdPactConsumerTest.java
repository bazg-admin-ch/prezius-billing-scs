package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.order;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bazg.prezius.billing.common.PactConsumerBaseTest;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationContext;
import ch.admin.bit.jeap.security.test.client.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.security.test.jws.JwsBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.annotation.Testable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import java.util.UUID;

import static au.com.dius.pact.consumer.dsl.LambdaDsl.newJsonBody;
import static org.assertj.core.api.Assertions.assertThat;

@PactTestFor(pactVersion = PactSpecVersion.V4, providerName = "bazg-prezius-order-scs")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ApiGetAnalysisOrderByIdPactConsumerTest extends PactConsumerBaseTest {

    private final AnalysisOrderRestApiAdapter analysisOrderRestApiAdapter;
    private final MockJeapOAuth2RestClientBuilderFactory mockRestClientBuilderFactory;

    private static final String PROVIDER = "bazg-prezius-order-scs";
    private static final String API_PATH_WITH_ID_PARAM = "/prezius-order/api/public/analysis-orders/%s";

    private String orderReadToken;
    //Values
    private final String ORDER_BUSINESS_ID = "240802-PMHM-08-327834";
    private final UUID ORDER_ID = UUID.fromString("22acc407-67a1-4717-8551-4b9b7ba43400");
    private final ControlOffice CONTROL_OFFICE = ControlOffice.BASC;
    private final Invoicing INVOICING = Invoicing.CLIENT_ACCOUNT;
    private final AnalysisType ANALYSIS_TYPE = AnalysisType.CONFORMITY_EVALUATION;
    private final AnalysisOption ANALYSIS_OPTION = AnalysisOption.CLEAN_SOLUTION;
    private final UUID POSITION_ID = UUID.fromString("5ad65f53-edb0-4e29-b44d-5492dbcbe632");

    @BeforeEach
    void init(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        final var semanticApplicationRole = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("order")
                .operation("read")
                .build();

        orderReadToken = jwsBuilderFactory.createValidForFixedLongPeriodBuilder("prezius-analysis-service", JeapAuthenticationContext.SYS)
                .withUserRoles(semanticApplicationRole)
                .build().serialize();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    @Testable
    V4Pact getById(final PactBuilder builder) {
        final String path = API_PATH_WITH_ID_PARAM.formatted(ORDER_ID);
        return builder
                .given("An analysis order with id %s is present".formatted(ORDER_ID))
                .expectsToReceiveHttpInteraction("A GET request to " + path, httpInteractionBuilder -> httpInteractionBuilder
                        .withRequest(httpRequestBuilder -> httpRequestBuilder
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + orderReadToken)
                                .method(HttpMethod.GET.name())
                                .path(path))
                        .willRespondWith(httpResponseBuilder -> httpResponseBuilder
                                .status(200)
                                .header("content-type", "application/json")
                                .body(newJsonBody(jsonBody ->
                                                jsonBody
                                                        .uuid("id", ORDER_ID)
                                                        .stringType("orderBusinessId", ORDER_BUSINESS_ID)
                                                        .stringType("office", CONTROL_OFFICE.name())
                                                        .stringType("businessPartnerId", "123")
                                                        .stringType("intermediaryBusinessPartnerId", "456")
                                                        .stringType("invoicing", INVOICING.name())
                                                        .stringType("analysisType", ANALYSIS_TYPE.name())
                                                        .stringType("analysisOption", ANALYSIS_OPTION.name())
                                                        .stringType("clientReference")
                                                        .booleanType("arbitraryAnalysisNeeded", true)
                                                        .booleanType("ag", true)
                                                        .booleanType("au", true)
                                                        .booleanType("pd", false)
                                                        .booleanType("pt", false)
                                                        .minArrayLike("positions", 1, position -> position
                                                                .uuid("id", POSITION_ID)
                                                                .uuid("orderId")
                                                                .stringType("orderBusinessId")
                                                                .integerType("number")
                                                                .stringType("description")
                                                                .booleanType("analysisDone", true)
                                                                .numberType("deliveryCost", 3.00)
                                                        )
                                        ).build()
                                )
                        )
                )
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getById")
    void getOrderById_whenCallWithOrderBusinessId_thenReceiveAnalysisOrder() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(orderReadToken);

        final AnalysisOrder resultOrder = analysisOrderRestApiAdapter.getById(ORDER_ID);

        assertThat(resultOrder).isNotNull();
        assertThat(resultOrder.id()).isEqualTo(ORDER_ID);
        assertThat(resultOrder.orderBusinessId()).isEqualTo(ORDER_BUSINESS_ID);
        assertThat(resultOrder.controlOffice()).isEqualTo(CONTROL_OFFICE);
        assertThat(resultOrder.invoicing()).isEqualTo(INVOICING);
        assertThat(resultOrder.analysisType()).isEqualTo(ANALYSIS_TYPE);
        assertThat(resultOrder.analysisOption()).isEqualTo(ANALYSIS_OPTION);
        assertThat(resultOrder.au()).isTrue();
        assertThat(resultOrder.ag()).isTrue();
        assertThat(resultOrder.pd()).isFalse();
        assertThat(resultOrder.pt()).isFalse();
        assertThat(resultOrder.arbitraryAnalysisNeeded()).isTrue();
        assertThat(resultOrder.positions().getFirst().id()).isEqualTo(POSITION_ID);
    }
}
