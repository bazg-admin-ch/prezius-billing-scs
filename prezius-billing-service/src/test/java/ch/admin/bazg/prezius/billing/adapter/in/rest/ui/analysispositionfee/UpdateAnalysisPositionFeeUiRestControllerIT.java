package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysispositionfee;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateAnalysisPositionOverridePriceUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class UpdateAnalysisPositionFeeUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UpdateAnalysisPositionOverridePriceUseCase updateAnalysisPositionOverridePriceUseCase;

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE = SemanticApplicationRole.builder()
                                                                                              .system("prezius")
                                                                                              .resource("billing")
                                                                                              .operation("update")
                                                                                              .build();

    private static final SemanticApplicationRole TEST_ROLE = SemanticApplicationRole.builder()
                                                                                            .system("prezius")
                                                                                            .resource("billing")
                                                                                            .operation("test")
                                                                                            .build();

    private static final String TEMPLATED_URI = "/api/ui/orders/%s/analysis-positions/%s/fees";

    @Test
    void whenRequestIsValid_thenReturnOk() {
        final var orderId = UUID.randomUUID();
        final var positionId = UUID.randomUUID();
        final String mockRequestBody = TestFileUtils.readRequestJson("update-analysis-position-fees.json");
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(BILLING_UPDATE_ROLE)
                .build();
        final var expectedAuthInfo = AuthorizationInfo.createCanAccessAll();

        assertDoesNotThrow(() -> this.mockMvc
                                   .perform(put(TEMPLATED_URI.formatted(orderId, positionId))
                                                    .with(authentication(authenticationToken))
                                                    .contentType(MediaType.APPLICATION_JSON)
                                                    .content(mockRequestBody))
                                   .andExpect(status().isNoContent())
                          );

        verify(updateAnalysisPositionOverridePriceUseCase).update(orderId, positionId, BigDecimal.valueOf(547.3), expectedAuthInfo);
    }

    @Test
    void whenUserIsBusinessPartner_thenReturnForbidden() {
        final String mockRequestBody = TestFileUtils.readRequestJson("update-analysis-position-fees.json");
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", BILLING_UPDATE_ROLE)
                .build();

        assertDoesNotThrow(() -> this.mockMvc
                                   .perform(put(TEMPLATED_URI.formatted(UUID.randomUUID(), UUID.randomUUID()))
                                                    .with(authentication(authenticationToken))
                                                    .contentType(MediaType.APPLICATION_JSON)
                                                    .content(mockRequestBody))
                                   .andExpect(status().isForbidden())
                          );
    }

    @Test
    void whenUseHasWrongRole_thenReturnOk() {
        final var positionId = UUID.randomUUID();
        final String mockRequestBody = TestFileUtils.readRequestJson("update-analysis-position-fees.json");
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(TEST_ROLE)
                .build();

        assertDoesNotThrow(() -> this.mockMvc
                                   .perform(put(TEMPLATED_URI.formatted(UUID.randomUUID(), positionId))
                                                    .with(authentication(authenticationToken))
                                                    .contentType(MediaType.APPLICATION_JSON)
                                                    .content(mockRequestBody))
                                   .andExpect(status().isForbidden())
                          );
    }
}
