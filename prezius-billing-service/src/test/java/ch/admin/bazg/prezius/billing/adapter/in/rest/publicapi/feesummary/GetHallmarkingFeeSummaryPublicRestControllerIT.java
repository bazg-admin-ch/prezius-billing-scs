package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingFeeSummaryResponseDto;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
class GetHallmarkingFeeSummaryPublicRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    @MockitoBean
    private StoreBusinessPartnersPort storeBusinessPartnersPort;

    private static final String API_PATH = "/api/public/hallmarking-orders/fee-summary";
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
                  "orderInput": {
                    "orderBusinessId": "orderBusinessId",
                    "orderId": "bdad2132-d0b5-465c-b292-20ed932ae974",
                    "businessPartnerId": "1000123456",
                    "hallmarkingLocation": "OFFICE",
                    "certifiedMaterial": false,
                    "positionsInput": [
                      {
                        "id": "aee1fc1d-b534-45e4-bda8-d3ef4f3cc4bb",
                        "batchCount": 1,
                        "pieceCount": 30,
                        "number": 2,
                        "goodsType": "WATCH_CASE",
                        "ag": true,
                        "au": false,
                        "pd": false,
                        "pt": false,
                        "deliveryCost": 10
                      },
                      {
                        "id": "aee1fc1d-b534-45e4-bda8-d3ef4f3cc5ee",
                        "batchCount": 1,
                        "pieceCount": 30,
                        "number": 1,
                        "goodsType": "WATCH_CASE",
                        "ag": true,
                        "au": false,
                        "pd": false,
                        "pt": false,
                        "deliveryCost": 0
                      }
                    ]
                  },
                  "complaintInput": [
                    {
                      "complaintId": "eb916d69-5481-4fe1-a8f5-09f670098f2f",
                      "positionId": "aee1fc1d-b534-45e4-bda8-d3ef4f3cc4bb",
                      "immediateCompliance": false,
                      "contestedBatchCount": 0,
                      "contestedPieceCount": 10
                    }
                  ],
                  "hallmarkingsPerPositionInput": {
                    "aee1fc1d-b534-45e4-bda8-d3ef4f3cc4bb": [
                      {
                        "hallmarkingType": "SINGLE_SWISS",
                        "hallmarkingMethod": "LASER"
                      }
                    ],
                    "aee1fc1d-b534-45e4-bda8-d3ef4f3cc5ee": [
                      {
                        "hallmarkingType": "SINGLE_SWISS",
                        "hallmarkingMethod": "LASER"
                      }
                    ]
                  }
                }
                """;

        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        when(getBusinessPartnersLocalPort.getById("1000123456")).thenReturn(Optional.of(businessPartnerGenerator.generate()));

        assertDoesNotThrow(() -> {
            final MockHttpServletResponse response = this.mockMvc.perform(post(API_PATH)
                            .content(informationForCalculationFeeSummaryDto)
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(jeapAuthenticationToken)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse();

            assertWith(objectMapper.readValue(response.getContentAsString(), new TypeReference<HallmarkingFeeSummaryResponseDto>() {
            }), result -> {
                assertThat(result.getFurtherFees()).isTrue();
                assertThat(result.getTotalCostWithVat()).isEqualTo(new BigDecimal("255.00"));
                assertThat(result.getPositionCosts()).hasSize(2);

                assertWith(result.getPositionCosts().getFirst(), positionCostOutput -> {
                    assertThat(positionCostOutput.getNumber()).isEqualTo(1);
                    assertThat(positionCostOutput.getPieceCount()).isEqualTo(30);
                    assertThat(positionCostOutput.getTotalPrice()).isEqualTo(new BigDecimal("147.00"));
                    assertThat(positionCostOutput.getPricePerPiece()).isEqualTo(new BigDecimal("4.90"));
                });

                assertWith(result.getPositionCosts().getLast(), positionCostOutput -> {
                    assertThat(positionCostOutput.getNumber()).isEqualTo(2);
                    assertThat(positionCostOutput.getPieceCount()).isEqualTo(20);
                    assertThat(positionCostOutput.getTotalPrice()).isEqualTo(new BigDecimal("98.00"));
                    assertThat(positionCostOutput.getPricePerPiece()).isEqualTo(new BigDecimal("4.90"));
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
