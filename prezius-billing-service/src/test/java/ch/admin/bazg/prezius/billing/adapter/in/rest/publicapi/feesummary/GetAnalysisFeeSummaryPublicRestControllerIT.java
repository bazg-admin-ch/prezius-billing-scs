package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisFeeSummaryResponseDto;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import tools.jackson.core.type.TypeReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertWith;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetAnalysisFeeSummaryPublicRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    @MockitoBean
    private StoreBusinessPartnersPort storeBusinessPartnersPort;

    private static final String API_PATH = "/api/public/analysis-orders/fee-summary";
    private static final String AUTHENTICATED_INTERMEDIARY_BUSINESS_PARTNER_ID = "1000131422";

    private static final SemanticApplicationRole PREZIUS_BILLING_READ_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant(null)
            .resource("billing")
            .operation("read")
            .build();
    private static final SemanticApplicationRole PREZIUS_BILLING_READ_WITH_TENANT = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("BAZG")
            .resource("billing")
            .operation("read")
            .build();

    @Test
    void createFeeSummary_whenBodyIsValidAndRightRole_thenReturnFeeSummaryDto() {
        final String informationForCalculationFeeSummaryDto = """
                {
                  "orderId": "94380f36-4454-4881-b032-b6356c19f5ee",
                  "businessPartnerId": "1000123456",
                  "intermediaryBusinessPartnerId": "1001234567",
                  "analysisType": "CONFORMITY_EVALUATION",
                  "analysisOption": "FUSED_LEAD_PATH",
                  "arbitraryAnalysisNeeded": true,
                  "au": false,
                  "ag": true,
                  "pt": false,
                  "pd": false,
                  "clientReference": "reference",
                  "positionsInput": [
                    {
                      "id": "aee1fc1d-b534-45e4-bda8-d3ef4f3cc4bb",
                      "number": 2,
                      "description": "",
                      "deliveryCost": 10,
                      "analysisFeeHours": 2.25
                    }
                  ]
                }
                """;

        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        when(getBusinessPartnersLocalPort.getById("1000123456")).thenReturn(Optional.of(businessPartnerGenerator.generate()));
        when(getBusinessPartnersLocalPort.getById("1001234567")).thenReturn(Optional.of(businessPartnerGenerator.generate()));

        assertDoesNotThrow(() -> {
            final MockHttpServletResponse response = this.mockMvc.perform(post(API_PATH)
                            .content(informationForCalculationFeeSummaryDto)
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(jeapAuthenticationToken)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse();

            assertWith(objectMapper.readValue(response.getContentAsString(), new TypeReference<AnalysisFeeSummaryResponseDto>() {
            }), result -> {
                assertThat(result.getFurtherFees()).isTrue();
                assertThat(result.getTotalCostWithVat()).isEqualTo(new BigDecimal("722.92"));
                assertThat(result.getPositionCosts()).hasSize(1);

                assertWith(result.getPositionCosts().getFirst(), positionCostOutput -> {
                    assertThat(positionCostOutput.getNumber()).isEqualTo(2);
                    assertThat(positionCostOutput.getTotalCosts()).isEqualTo(BigDecimal.valueOf(658.75));
                });
            });
        });
    }

    @Test
    void createFeeSummary_whenBodyIsEmpty_thenReturnBadRequest() {
        final JeapAuthenticationToken authentication = createAuthenticationForUserRoles(PREZIUS_BILLING_READ_ROLE);

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(API_PATH)
                            .content("")
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(authentication)))
                    .andExpect(status().isBadRequest())
                    .andReturn().getResponse();
        });
    }

    @Test
    void createFeeSummary_whenUserIsBP_thenReturnForbidden() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles(AUTHENTICATED_INTERMEDIARY_BUSINESS_PARTNER_ID, PREZIUS_BILLING_READ_ROLE)
                .build();

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(API_PATH)
                            .content("{}")
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(jeapAuthenticationToken)))
                    .andExpect(status().isForbidden())
                    .andReturn().getResponse();
        });
    }

    @Test
    void createFeeSummary_whenUserIsFromControllOffice_thenReturnForbidden() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(PREZIUS_BILLING_READ_WITH_TENANT)
                .build();

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(API_PATH)
                            .content("{}")
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(jeapAuthenticationToken)))
                    .andExpect(status().isForbidden())
                    .andReturn().getResponse();
        });
    }

    private JeapAuthenticationToken createAuthenticationForUserRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(userroles).build();
    }
}
