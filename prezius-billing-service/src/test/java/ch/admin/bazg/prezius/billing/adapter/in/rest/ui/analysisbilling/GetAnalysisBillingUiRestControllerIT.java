package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisbilling;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisBillingsQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.domain.persisted.Vat.STANDARD_VAT;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetAnalysisBillingUiRestControllerIT extends ITBase {

    private static final String API_PATH = "/api/ui/analysis-orders/%s/billings";
    private static final SemanticApplicationRole PREZIUS_BILLING_READ_ROLE = SemanticApplicationRole.builder()
                                                                                             .system("prezius")
                                                                                             .tenant(null)
                                                                                             .resource("billing")
                                                                                             .operation("read")
                                                                                             .build();
    private static final SemanticApplicationRole PREZIUS_BILLING_READ_ROLE_TENANT_BAZG = SemanticApplicationRole.builder()
                                                                                                         .system("prezius")
                                                                                                         .tenant("BAZG")
                                                                                                         .resource("billing")
                                                                                                         .operation("read")
                                                                                                         .build();
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private GetAnalysisBillingsQuery getAnalysisBillingsQuery;

    @Test
    void getAnalysisBilling_whenRightRole_thenReturn200() {
        final String expectedResponseBody = TestFileUtils.readResponseJson("get-analysis-billing-by-order.json");
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", PREZIUS_BILLING_READ_ROLE)
                .build();
        final var orderId = UUID.fromString("d0a38069-1e17-4429-b751-77ee66fc06ab");
        final var positionId = UUID.fromString("f6765289-fdcf-4f15-9472-2c8bdea6a41a");
        final var url = API_PATH.formatted(orderId);
        final var billingPosition = billingPositionGenerator.generateForAnalysis(
                p -> p
                        .id(UUID.fromString("7f9d1751-71e5-4aa2-bb08-a1cbbe8bb903"))
                        .positionId(positionId)
                        .positionNumber(1)
                        .price(BigDecimal.valueOf(34.0))
                        .description("position description"));
        final var analysisBilling = BillingGenerator.generateForAnalysisWithCustomTotalCosts(
                b -> b
                        .id(UUID.fromString(orderId.toString()))
                        .analysisPositions(List.of(billingPosition))
                        .metals(List.of(Metal.GOLD, Metal.PALLADIUM))
                        .shippingCosts(BigDecimal.valueOf(2.5))
                        .packingCosts(BigDecimal.valueOf(1.0))
                        .totalCostNoVat(BigDecimal.valueOf(245.0))
                        .totalCostWithVat(BigDecimal.valueOf(256.3))
                        .vat(new Vat(BigDecimal.valueOf(7.6), STANDARD_VAT, BigDecimal.valueOf(0.9)))
                        .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                        .analysisOption(AnalysisOption.CLEAN_SOLUTION)
                        .clientReference("clientReference abc"));
        final var fee = feeGenerator.generateForAnalysis(
                f -> f
                        .orderId(orderId)
                        .orderBusinessId("241205-PMAN-01-111999")
                        .packingFeeHours(BigDecimal.valueOf(3.0))
                                                        );
        when(getAnalysisBillingsQuery.getByOrderId(any(), any()))
                .thenReturn(new GetAnalysisBillingsQuery.Output(
                        orderId,
                        fee.getOrderBusinessId(),
                        analysisBilling,
                        fee,
                        "https://chartera-output.ch/order",
                        true,
                        Map.of(positionId, BigDecimal.valueOf(763.4))));

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url).with(authentication(jeapAuthenticationToken)))
                        .andExpect(status().isOk())
                        .andExpect(content().json(expectedResponseBody));
            verify(getAnalysisBillingsQuery).getByOrderId(eq(orderId), any());
        });
    }


    @Test
    void getAnalysisBilling_whenMatchingTenantRole_thenReturn200() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE_TENANT_BAZG).build();
        final var orderId = UUID.randomUUID();
        final var url = API_PATH.formatted(orderId);
        final var analysisBilling = BillingGenerator.generateForAnalysis();
        final var fee = feeGenerator.generateForAnalysis();
        when(getAnalysisBillingsQuery.getByOrderId(any(), any()))
                .thenReturn(new GetAnalysisBillingsQuery.Output(orderId, "businessId", analysisBilling, fee, "deeplink", false, Map.of()));

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url).with(authentication(jeapAuthenticationToken)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.analysisType").value(analysisBilling.getAnalysisType().toString()))
                        .andExpect(jsonPath("$.clientReference", is(analysisBilling.getClientReference())));
            verify(getAnalysisBillingsQuery).getByOrderId(eq(orderId), any());
        });
    }

    @Test
    void getAnalysisBilling_whenUserHasNoRole_thenReturn403() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(SemanticApplicationRole.builder()
                                                      .system("prezius")
                                                      .resource("billing")
                                                      .operation("test")
                                                      .build())
                .build();
        final var url = API_PATH.formatted(UUID.randomUUID());

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url).with(authentication(jeapAuthenticationToken)))
                        .andExpect(status().isForbidden());

            verify(getAnalysisBillingsQuery, never()).getByOrderId(any(), any());
        });
    }

}
