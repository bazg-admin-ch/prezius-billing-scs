package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisfee;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateAnalysisFeePackingHoursUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisOrderInStatusDoneNotMutableException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class UpdateAnalysisFeeUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UpdateAnalysisFeePackingHoursUseCase updateAnalysisFeePackingHoursUseCase;

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("billing")
            .operation("update")
            .build();

    private static final SemanticApplicationRole PREZIUS_TEST_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("billing")
            .operation("test")
            .build();

    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID ANALYSIS_FEE_ID = UUID.randomUUID();
    private static final BigDecimal PACKING_FEE_HOURS = BigDecimal.ONE;
    private static final AnalysisFee UPDATED_ANALYSIS_FEE = AnalysisFee
            .builder()
            .id(ANALYSIS_FEE_ID)
            .packingFeeHours(PACKING_FEE_HOURS)
            .controlOffice(ControlOffice.BIEC)
            .build();
    private static final String REQUEST_BODY = "{\"packingFeeHours\": \"%s\" }".formatted(PACKING_FEE_HOURS.toString());
    private static final String TEMPLATED_URI = "/api/ui/orders/%s/analysis-fees";

    @Test
    void updateAnalysisFee_whenExistingIdAndValidPackingFeeHours_thenReturnSuccessStatusOK() {
        String mockRequestBody = TestFileUtils.readRequestJson("update-analysis-fees.json");
        when(updateAnalysisFeePackingHoursUseCase.update(any(), any(), any())).thenReturn(UPDATED_ANALYSIS_FEE);
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", BILLING_UPDATE_ROLE)
                .build();
        final var expectedAuthInfo = new AuthorizationInfo(false, List.of("123"), List.of());
        final String expectedResponse = """
                {
                  "id": "%s",
                  "packingFeeHours": %s
                }
                """.formatted(ANALYSIS_FEE_ID, PACKING_FEE_HOURS);

        assertDoesNotThrow(() ->
                this.mockMvc
                        .perform(put(TEMPLATED_URI.formatted(ORDER_ID)).with(authentication(authenticationToken))
                                                                              .contentType(MediaType.APPLICATION_JSON)
                                                                              .content(mockRequestBody))
                        .andExpect(status().isOk())
                        .andExpect(MockMvcResultMatchers.content().json(expectedResponse))
        );

        verify(updateAnalysisFeePackingHoursUseCase).update(ORDER_ID, BigDecimal.valueOf(6.75), expectedAuthInfo);
    }

    @Test
    void updateAnalysisFee_whenAnalysisFeeHoursIdDoesNotExist_thenReturnStatusNOT_FOUND() {
        when(updateAnalysisFeePackingHoursUseCase.update(any(), any(), any())).thenThrow(new AnalysisFeeNotFoundException("id", ANALYSIS_FEE_ID.toString()));
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", BILLING_UPDATE_ROLE)
                .build();

        assertDoesNotThrow(() ->
                this.mockMvc
                        .perform(put(TEMPLATED_URI.formatted(ANALYSIS_FEE_ID)).with(authentication(authenticationToken)).contentType(MediaType.APPLICATION_JSON).content(REQUEST_BODY))
                        .andExpect(status().isNotFound())
        );
    }

    @Test
    void updateAnalysisFee_whenPackingFeeHoursNotValid_thenReturnStatusUNPROCESSABLE_ENTITY() {
        when(updateAnalysisFeePackingHoursUseCase.update(any(), any(), any()))
                .thenThrow(
                        new ConstraintViolationException(
                                new HashSet<ConstraintViolation<BigDecimal>>())
                        );
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", BILLING_UPDATE_ROLE)
                .build();

        assertDoesNotThrow(() ->
                this.mockMvc
                        .perform(put(TEMPLATED_URI.formatted(ANALYSIS_FEE_ID)).with(authentication(authenticationToken)).contentType(MediaType.APPLICATION_JSON).content(REQUEST_BODY))
                        .andExpect(status().isUnprocessableEntity())
        );
    }

    @Test
    void updateAnalysisFee_whenOrderStatusIsDONE_thenReturnStatusUNPROCESSABLE_ENTITY() {
        when(updateAnalysisFeePackingHoursUseCase.update(any(), any(), any()))
                .thenThrow(
                        new AnalysisOrderInStatusDoneNotMutableException(UUID.randomUUID()));
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", BILLING_UPDATE_ROLE)
                .build();

        assertDoesNotThrow(() ->
                this.mockMvc
                        .perform(put(TEMPLATED_URI.formatted(ANALYSIS_FEE_ID)).with(authentication(authenticationToken)).contentType(MediaType.APPLICATION_JSON).content(REQUEST_BODY))
                        .andExpect(status().isConflict())
        );
    }

    @Test
    void whenMissingRole_thenReturnStatusForbidden() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("bp", PREZIUS_TEST_ROLE).build();
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(put(TEMPLATED_URI.formatted(ANALYSIS_FEE_ID)).with(authentication(authenticationToken)).contentType(MediaType.APPLICATION_JSON).content(REQUEST_BODY))
                    .andExpect(status().isForbidden());
        });
    }

    @Test
    void whenWrongTenant_thenReturnStatusForbidden() {
        when(updateAnalysisFeePackingHoursUseCase.update(any(), any(), any()))
                .thenThrow(new AccessDeniedException("Access denied"));

        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("bp", BILLING_UPDATE_ROLE).build();
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(put(TEMPLATED_URI.formatted(ANALYSIS_FEE_ID)).with(authentication(authenticationToken)).contentType(MediaType.APPLICATION_JSON).content(REQUEST_BODY))
                    .andExpect(status().isForbidden());
        });
    }
}
