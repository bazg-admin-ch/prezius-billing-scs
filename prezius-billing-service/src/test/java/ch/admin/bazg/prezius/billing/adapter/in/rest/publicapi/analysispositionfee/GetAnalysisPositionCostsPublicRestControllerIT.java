package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysispositionfee;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisPositionCostsQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetAnalysisPositionCostsPublicRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    private static final String API_PATH = "/api/public/analysis-positions/%s/costs";

    private static final SemanticApplicationRole PREZIUS_BILLING_READ_ROLE = SemanticApplicationRole.builder()
                                                                                             .system("prezius")
                                                                                             .tenant(null)
                                                                                             .resource("billing")
                                                                                             .operation("read")
                                                                                             .build();

    @MockitoBean
    private GetAnalysisPositionCostsQuery getAnalysisPositionCostsQuery;

    private final String expectedResponse = """
            {
              "costs": 147.35,
              "isOverriddenByEmployee": true
            }
            """;

    @Test
    void whenRightRoleAndCompleteSetOfParamsIsSet_thenReturnCorrectResponse() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        final var positionId = UUID.randomUUID();
        final var url = API_PATH.formatted(positionId);
        final var output = new GetAnalysisPositionCostsQuery.Output(BigDecimal.valueOf(147.35), true);
        when(getAnalysisPositionCostsQuery.getByPositionId(any())).thenReturn(output);

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .param("fee-hours", "2.5")
                                         .param("analysis-type", AnalysisType.CONFORMITY_EVALUATION.name())
                                         .param("analysis-option", AnalysisOption.CLEAN_SOLUTION.name())
                                         .param("arbitrary-analysis-needed", "true")
                                         .param("ag", "true")
                                         .param("au", "true")
                                         .param("pd", "true")
                                         .param("pt", "true")

                                )
                        .andExpect(status().isOk())
                        .andExpect(content().json(expectedResponse));
            final var argumentCaptor = ArgumentCaptor.forClass(GetAnalysisPositionCostsQuery.Input.class);
            verify(getAnalysisPositionCostsQuery).getByPositionId(argumentCaptor.capture());
            assertThat(argumentCaptor.getValue().positionId()).isEqualTo(positionId);
            assertThat(argumentCaptor.getValue().feeHours()).isEqualByComparingTo(BigDecimal.valueOf(2.5));
            assertThat(argumentCaptor.getValue().analysisType()).isEqualTo(AnalysisType.CONFORMITY_EVALUATION);
            assertThat(argumentCaptor.getValue().analysisOption()).isEqualTo(AnalysisOption.CLEAN_SOLUTION);
            assertThat(argumentCaptor.getValue().arbitraryAnalysisNeeded()).isTrue();
            assertThat(argumentCaptor.getValue().au()).isTrue();
            assertThat(argumentCaptor.getValue().ag()).isTrue();
            assertThat(argumentCaptor.getValue().pd()).isTrue();
            assertThat(argumentCaptor.getValue().pt()).isTrue();
        });

    }

    @Test
    void whenRightRoleAndMinimalSetOfParamsIsSet_thenReturnCorrectResponse() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        final var positionId = UUID.randomUUID();
        final var url = API_PATH.formatted(positionId);
        final var output = new GetAnalysisPositionCostsQuery.Output(BigDecimal.valueOf(147.35), true);
        when(getAnalysisPositionCostsQuery.getByPositionId(any())).thenReturn(output);

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .param("fee-hours", "5")
                                         .param("analysis-type", AnalysisType.DETERMINATION_ON_MELTING_POINT.name())

                                )
                        .andExpect(status().isOk())
                        .andExpect(content().json(expectedResponse));
            final var argumentCaptor = ArgumentCaptor.forClass(GetAnalysisPositionCostsQuery.Input.class);
            verify(getAnalysisPositionCostsQuery).getByPositionId(argumentCaptor.capture());
            assertThat(argumentCaptor.getValue().positionId()).isEqualTo(positionId);
            assertThat(argumentCaptor.getValue().feeHours()).isEqualByComparingTo(BigDecimal.valueOf(5.0));
            assertThat(argumentCaptor.getValue().analysisType()).isEqualTo(AnalysisType.DETERMINATION_ON_MELTING_POINT);
            assertThat(argumentCaptor.getValue().analysisOption()).isNull();
            assertThat(argumentCaptor.getValue().arbitraryAnalysisNeeded()).isFalse();
            assertThat(argumentCaptor.getValue().au()).isFalse();
            assertThat(argumentCaptor.getValue().ag()).isFalse();
            assertThat(argumentCaptor.getValue().pd()).isFalse();
            assertThat(argumentCaptor.getValue().pt()).isFalse();
        });

    }

    @Test
    void whenFeeHoursIsNotSet_thenReturn400() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        final var url = API_PATH.formatted(UUID.randomUUID());

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .param("analysis-type", AnalysisType.DETERMINATION_ON_MELTING_POINT.name())

                                )
                        .andExpect(status().isBadRequest());
        });

    }

    @Test
    void whenAnalysisTypeIsNotSet_thenReturn400() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        final var url = API_PATH.formatted(UUID.randomUUID());

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .param("fee-hours", "5")
                                )
                        .andExpect(status().isBadRequest());
        });

    }

    @Test
    void whenFeeHoursIsNotANumber_thenReturn400() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        final var url = API_PATH.formatted(UUID.randomUUID());

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .param("fee-hours", "two")
                                         .param("analysis-type", AnalysisType.DETERMINATION_ON_MELTING_POINT.name())
                                )
                        .andExpect(status().isBadRequest());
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
            this.mockMvc.perform(get(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .param("fee-hours", "3")
                                         .param("analysis-type", AnalysisType.DETERMINATION_ON_MELTING_POINT.name())
                                )
                        .andExpect(status().isForbidden());
        });
    }

}