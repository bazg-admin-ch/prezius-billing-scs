package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingBillingQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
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
import java.util.UUID;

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
class GetHallmarkingBillingUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    private static final String API_PATH = "/api/ui/hallmarking-orders/%s/billings";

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

    @MockitoBean
    private GetHallmarkingBillingQuery getHallmarkingBillingQuery;

    @Test
    void getBilling_whenRightRole_thenReturn200() {
        final String expectedResponseBody = TestFileUtils.readResponseJson("get-hallmarking-billing-by-order.json");
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", PREZIUS_BILLING_READ_ROLE)
                .build();
        final var orderId = UUID.fromString("d0a38069-1e17-4429-b751-77ee66fc06ab");
        final var url = API_PATH.formatted(orderId);
        final var billingPosition = billingPositionGenerator.generateForHallmarking(
                p -> p
                        .id(UUID.fromString("7f9d1751-71e5-4aa2-bb08-a1cbbe8bb903"))
                        .positionNumber(1)
                        .price(BigDecimal.valueOf(34.0))
                        .notContestedBatchCount(5)
                        .notContestedPieceCount(100));
        final var billing = BillingGenerator.generateForHallmarkingWithCustomTotalCosts(
                b -> b
                        .id(orderId)
                        .hallmarkingPositions(List.of(billingPosition))
                        .acceptanceCosts(BigDecimal.valueOf(10.5))
                        .shippingCosts(BigDecimal.valueOf(2.5))
                        .transferCosts(BigDecimal.valueOf(1.0))
                        .additionalContractCosts(BigDecimal.valueOf(5.0))
                        .onSiteControlHallmarkingCosts(BigDecimal.valueOf(150.0))
                        .onSiteTransferCosts(BigDecimal.valueOf(100.0))
                        .packingCosts(BigDecimal.valueOf(75.0))
                        .complaintControlCosts(BigDecimal.valueOf(25.0))
                        .totalCostNoVat(BigDecimal.valueOf(403.0))
                        .totalCostWithVat(BigDecimal.valueOf(433.63))
                        .vat(new Vat(BigDecimal.valueOf(403.0), BigDecimal.valueOf(7.6), BigDecimal.valueOf(30.63))));
        final var fee = feeGenerator.generateForHallmarking(
                f -> f
                        .orderId(orderId)
                        .orderBusinessId("241205-PHAL-01-111999")
                        .onSiteControlHallmarkingFeeHours(BigDecimal.valueOf(3.0))
                        .onSiteTransferFeeHours(BigDecimal.valueOf(2.0))
                        .packingFeeHours(BigDecimal.valueOf(1.5))
                        .complaintFeeHours(BigDecimal.valueOf(0.5)));
        final var documentLink = "https://chartera-output.ch/hallmarking";
        when(getHallmarkingBillingQuery.getOrCalculateByOrder(any(), any()))
                .thenReturn(new GetHallmarkingBillingQuery.Output(billing, fee, orderId, "241205-PHAL-01-111999", documentLink, false));

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url).with(authentication(jeapAuthenticationToken)))
                        .andExpect(status().isOk())
                        .andExpect(content().json(expectedResponseBody));
            verify(getHallmarkingBillingQuery).getOrCalculateByOrder(eq(orderId), any());
        });
    }


    @Test
    void getBilling_whenMatchingTenantRole_thenReturn200() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE_TENANT_BAZG).build();
        final var orderId = UUID.randomUUID();
        final var url = API_PATH.formatted(orderId);
        final var billing = BillingGenerator.generateForHallmarking();
        final var documentLink = "whatever";
        when(getHallmarkingBillingQuery.getOrCalculateByOrder(any(), any()))
                .thenReturn(new GetHallmarkingBillingQuery.Output(billing, null, orderId, "oid", documentLink, true));

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url).with(authentication(jeapAuthenticationToken)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.acceptanceFee").value(billing.getAcceptanceCosts()))
                        .andExpect(jsonPath("$.costsSummaryDocumentDeeplink", is(documentLink)));
            verify(getHallmarkingBillingQuery).getOrCalculateByOrder(eq(orderId), any());
        });
    }

    @Test
    void getBilling_whenUserHasNoRole_thenReturn403() {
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

            verify(getHallmarkingBillingQuery, never()).getOrCalculateByOrder(any(), any());
        });
    }

}
