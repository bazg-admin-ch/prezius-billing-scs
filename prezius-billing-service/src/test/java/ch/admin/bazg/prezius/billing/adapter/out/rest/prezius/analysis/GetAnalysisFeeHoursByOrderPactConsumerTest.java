package ch.admin.bazg.prezius.billing.adapter.out.rest.prezius.analysis;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bazg.prezius.billing.common.PactConsumerBaseTest;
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

import java.math.BigDecimal;
import java.util.UUID;

import static au.com.dius.pact.consumer.dsl.LambdaDsl.newJsonBody;
import static org.assertj.core.api.Assertions.assertThat;

@PactTestFor(pactVersion = PactSpecVersion.V4, providerName = "bazg-prezius-analysis-scs")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetAnalysisFeeHoursByOrderPactConsumerTest extends PactConsumerBaseTest {

    private final MockJeapOAuth2RestClientBuilderFactory restClientBuilderFactory;
    private final AnalysisRestApiAdapter analysisRestApiAdapter;

    private static final String PROVIDER = "bazg-prezius-analysis-scs";
    private static final String API_PATH = "/prezius-analysis/api";
    private static final UUID ORDER_ID = UUID.fromString("fef62829-75ba-4d58-b7f2-04536c627434");
    private static final UUID POSITION_UUID = UUID.fromString("20c68243-e6b6-41c1-b75f-c5166fbea8da");
    private static final BigDecimal ANALYSIS_FEE_HOURS = BigDecimal.valueOf(3.75);
    private String analysisToken;

    @BeforeEach
    void init(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        final SemanticApplicationRole semanticHallmarkingApplicationRole = SemanticApplicationRole.builder()
                                                                                                .system("prezius")
                                                                                                .resource("analysis")
                                                                                                .operation("read")
                                                                                                .build();

        analysisToken = jwsBuilderFactory.createValidForFixedLongPeriodBuilder("prezius-client", JeapAuthenticationContext.SYS)
                                          .withUserRoles(semanticHallmarkingApplicationRole)
                                          .build().serialize();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    @SuppressWarnings("unused")
    private V4Pact getAnalysisFeeHoursByOrderId(final PactBuilder builder) {
        final String path = API_PATH + "/public/orders/%s/positions/fee-hours".formatted(ORDER_ID.toString());
        return builder
                .given( "A positionAnalysis with orderId fef62829-75ba-4d58-b7f2-04536c627434 and positionId 20c68243-e6b6-41c1-b75f-c5166fbea8da is present")
                .expectsToReceiveHttpInteraction("A GET request to " + path, httpInteractionBuilder -> httpInteractionBuilder
                        .withRequest(httpRequestBuilder -> httpRequestBuilder
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + analysisToken)
                                .method(HttpMethod.GET.name())
                                .path(path))
                        .willRespondWith(httpResponseBuilder -> httpResponseBuilder
                                .status(200)
                                .header("content-type", "application/json")
                                .body(newJsonBody(body -> body
                                                          .numberValue(POSITION_UUID.toString(), ANALYSIS_FEE_HOURS)
                                        ).build()
                                )))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getAnalysisFeeHoursByOrderId")
    void testGetAnalysisFeeHoursByOrderId() {
        restClientBuilderFactory.getAuthTokenProvider().setAuthToken(analysisToken);

        final var analysisFeeHoursPerPositionMap = analysisRestApiAdapter.getAnalysisFeeHoursPerPosition(ORDER_ID);

        assertThat(analysisFeeHoursPerPositionMap).hasSize(1);
        assertThat(analysisFeeHoursPerPositionMap.get(POSITION_UUID)).isEqualByComparingTo(ANALYSIS_FEE_HOURS);
    }
}
