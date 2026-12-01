package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysisbilling;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedAnalysisBillingQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetFinalizedAnalysisBillingPublicRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    private static final String API_PATH = "/api/public/analysis-orders/%s/billings";

    private static final SemanticApplicationRole PREZIUS_BILLING_READ_ROLE = SemanticApplicationRole.builder()
                                                                                             .system("prezius")
                                                                                             .tenant(null)
                                                                                             .resource("billing")
                                                                                             .operation("read")
                                                                                             .build();

    @MockitoBean
    private GetFinalizedAnalysisBillingQuery getFinalizedAnalysisBillingQuery;


    @Test
    void getBilling_whenRightRole_thenReturn200() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_READ_ROLE).build();
        final var orderId = UUID.randomUUID();
        final var url = API_PATH.formatted(orderId);
        final var billing = BillingGenerator.generateForAnalysis();
        when(getFinalizedAnalysisBillingQuery.getByOrderId(orderId)).thenReturn(new GetFinalizedAnalysisBillingQuery.Output(billing, null));

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url).with(authentication(jeapAuthenticationToken)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.clientReference").value(billing.getClientReference()));
            verify(getFinalizedAnalysisBillingQuery).getByOrderId(orderId);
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

            verify(getFinalizedAnalysisBillingQuery, never()).getByOrderId(any());
        });
    }

}