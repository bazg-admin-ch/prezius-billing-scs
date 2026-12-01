package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.manual;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateManualInvoiceItemUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GenerateManualInvoiceItemRestControllerIT extends ITBase {

    private static final String API_PATH = "/ui-api/manual-invoice-items";

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("billing")
            .operation("update")
            .build();

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE_TENANT_BAZG = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("BAZG")
            .resource("billing")
            .operation("update")
            .build();

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE_TENANT_NE = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("NE")
            .resource("billing")
            .operation("update")
            .build();

    private static final SemanticApplicationRole BILLING_TEST_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("billing")
            .operation("test")
            .build();

    private static final String VALID_REQUEST_BODY = """
            {
              "businessPartnerId": "1000143862",
              "billableBusinessId": "MANUAL-2025-001",
              "controlOffice": "BIEC",
              "positions": [
                {
                  "feeRubric": "HALLMARKING",
                  "costNoVat": 150.0
                }
              ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateManualInvoiceItemUseCase createManualInvoiceItemUseCase;

    @Test
    void createManualInvoiceItem_whenValidRequestAndCorrectRole_thenReturnNoContent() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_BAZG)
                .build();

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(VALID_REQUEST_BODY))
                        .andExpect(status().isNoContent())
        );

        final ArgumentCaptor<CreateManualInvoiceItemUseCase.Input> captor = ArgumentCaptor.forClass(CreateManualInvoiceItemUseCase.Input.class);
        verify(createManualInvoiceItemUseCase).process(captor.capture());
        assertThat(captor.getValue().businessPartnerId()).isEqualTo("1000143862");
        assertThat(captor.getValue().billableBusinessId()).isEqualTo("MANUAL-2025-001");
        assertThat(captor.getValue().controlOffice()).isEqualTo(ControlOffice.BIEC);
        assertThat(captor.getValue().isBazgEmployee()).isTrue();
    }

    @Test
    void createManualInvoiceItem_whenUserHasBusinessPartnerRole_thenReturnStatusForbidden() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("1000143862", BILLING_UPDATE_ROLE)
                .build();

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(VALID_REQUEST_BODY))
                        .andExpect(status().isForbidden())
        );

        verify(createManualInvoiceItemUseCase, never()).process(any());
    }

    @Test
    void createManualInvoiceItem_whenTenantLessEmployee_thenReturnNoContentAndBazgEmployee() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE)
                .build();

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(VALID_REQUEST_BODY))
                        .andExpect(status().isNoContent())
        );

        final ArgumentCaptor<CreateManualInvoiceItemUseCase.Input> captor = ArgumentCaptor.forClass(CreateManualInvoiceItemUseCase.Input.class);
        verify(createManualInvoiceItemUseCase).process(captor.capture());
        assertThat(captor.getValue().isBazgEmployee()).isTrue();
    }

    @Test
    void createManualInvoiceItem_whenNeEmployeeWithCdfcAndHallmarking_thenReturnNoContentAndNotBazgEmployee() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();
        final String requestBody = """
                {
                  "businessPartnerId": "1000143862",
                  "billableBusinessId": "MANUAL-2025-001",
                  "controlOffice": "CDFC",
                  "positions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 150.0
                    }
                  ]
                }
                """;

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody))
                        .andExpect(status().isNoContent())
        );

        final ArgumentCaptor<CreateManualInvoiceItemUseCase.Input> captor = ArgumentCaptor.forClass(CreateManualInvoiceItemUseCase.Input.class);
        verify(createManualInvoiceItemUseCase).process(captor.capture());
        assertThat(captor.getValue().controlOffice()).isEqualTo(ControlOffice.CDFC);
        assertThat(captor.getValue().isBazgEmployee()).isFalse();
        assertThat(captor.getValue().positions())
                .extracting(CreateManualInvoiceItemUseCase.Input.Position::feeRubric)
                .containsExactly(FeeRubric.HALLMARKING);
    }

    @Test
    void createManualInvoiceItem_whenUserHasBazgAndNeRoles_thenReturnNoContentAndBazgEmployee() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_BAZG, BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(VALID_REQUEST_BODY))
                        .andExpect(status().isNoContent())
        );

        final ArgumentCaptor<CreateManualInvoiceItemUseCase.Input> captor = ArgumentCaptor.forClass(CreateManualInvoiceItemUseCase.Input.class);
        verify(createManualInvoiceItemUseCase).process(captor.capture());
        assertThat(captor.getValue().isBazgEmployee()).isTrue();
    }

    @Test
    void createManualInvoiceItem_whenMissingControlOffice_thenReturnBadRequest() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_BAZG)
                .build();
        final String requestBody = """
                {
                  "businessPartnerId": "1000143862",
                  "billableBusinessId": "MANUAL-2025-001",
                  "positions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 150.0
                    }
                  ]
                }
                """;

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody))
                        .andExpect(status().isBadRequest())
        );

        verify(createManualInvoiceItemUseCase, never()).process(any());
    }

    @Test
    void createManualInvoiceItem_whenExternalRecipientWithoutBusinessPartnerId_thenReturnNoContentAndPassExternalRecipientToUseCase() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE)
                .build();
        final String requestBody = """
                {
                  "billableBusinessId": "MANUAL-2025-001",
                  "controlOffice": "CDFC",
                  "positions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 150.0
                    }
                  ],
                  "externalRecipient": {
                    "name": "Max Muster",
                    "addressStreet": "Bahnhofstrasse",
                    "addressStreetNumber": "12a",
                    "zipCode": "3003",
                    "city": "Bern",
                    "countryCode": "CH",
                    "correspondenceLanguage": "de"
                  }
                }
                """;

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody))
                        .andExpect(status().isNoContent())
        );

        final ArgumentCaptor<CreateManualInvoiceItemUseCase.Input> captor = ArgumentCaptor.forClass(CreateManualInvoiceItemUseCase.Input.class);
        verify(createManualInvoiceItemUseCase).process(captor.capture());
        assertThat(captor.getValue().businessPartnerId()).isNull();
        assertThat(captor.getValue().externalRecipient().name()).isEqualTo("Max Muster");
        assertThat(captor.getValue().externalRecipient().addressStreetNumber()).isEqualTo("12a");
        assertThat(captor.getValue().externalRecipient().countryCode()).isEqualTo("CH");
        assertThat(captor.getValue().externalRecipient().correspondenceLanguage()).isEqualTo("de");
    }

    @Test
    void createManualInvoiceItem_whenMissingBillableBusinessId_thenReturnBadRequest() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE)
                .build();
        final String requestBody = """
                {
                  "businessPartnerId": "1000143862",
                  "controlOffice": "BAZG",
                  "positions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 150.0
                    }
                  ]
                }
                """;

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody))
                        .andExpect(status().isBadRequest())
        );

        verify(createManualInvoiceItemUseCase, never()).process(any());
    }

    @Test
    void createManualInvoiceItem_whenEmptyPositions_thenReturnBadRequest() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE)
                .build();
        final String requestBody = """
                {
                  "businessPartnerId": "1000143862",
                  "billableBusinessId": "MANUAL-2025-001",
                  "controlOffice": "BAZG",
                  "positions": []
                }
                """;

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody))
                        .andExpect(status().isBadRequest())
        );

        verify(createManualInvoiceItemUseCase, never()).process(any());
    }

    @Test
    void createManualInvoiceItem_whenMissingPositions_thenReturnBadRequest() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE)
                .build();
        final String requestBody = """
                {
                  "businessPartnerId": "1000143862",
                  "billableBusinessId": "MANUAL-2025-001",
                  "controlOffice": "BAZG"
                }
                """;

        assertDoesNotThrow(() ->
                this.mockMvc.perform(post(API_PATH)
                                .with(authentication(authenticationToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody))
                        .andExpect(status().isBadRequest())
        );

        verify(createManualInvoiceItemUseCase, never()).process(any());
    }
}
