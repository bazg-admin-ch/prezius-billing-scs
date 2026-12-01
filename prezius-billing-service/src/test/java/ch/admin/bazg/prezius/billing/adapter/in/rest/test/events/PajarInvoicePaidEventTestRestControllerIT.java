package ch.admin.bazg.prezius.billing.adapter.in.rest.test.events;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.MarkInvoiceAsPaidUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class PajarInvoicePaidEventTestRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MarkInvoiceAsPaidUseCase markInvoiceAsPaidUseCase;

    private static final SemanticApplicationRole PREZIUS_DEVOPS_ROLE = SemanticApplicationRole.builder()
                                                                                                    .system("prezius")
                                                                                                    .tenant(null)
                                                                                                    .resource("errorhandling")
                                                                                                    .operation("retry")
                                                                                                    .build();

    @Test
    void whenValidRequestIsReceived_thenCallMarkInvoiceAsPaidUseCase() throws Exception {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_DEVOPS_ROLE).build();
        final var request = """
                {
                    "externalInvoiceId": "external_45"
                }
                """;

        mockMvc.perform(post("/test-api/events/pajarinvoicepaid").with(authentication(jeapAuthenticationToken))
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isNoContent());

        verify(markInvoiceAsPaidUseCase).process(eq("external_45"), any(LocalDateTime.class));
    }

    @Test
    void whenExternalInvoiceIdIsMissing_thenReturnBadRequest() throws Exception {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_DEVOPS_ROLE).build();
        final var request = """
                {
                    "externalInvoiceId": null
                }
                """;

        mockMvc.perform(post("/test-api/events/pajarinvoicepaid").with(authentication(jeapAuthenticationToken))
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void whenPaidAtIsSetInRequest_thenCallMarkInvoiceAsPaidUseCaseWithProvidedPaidAt() throws Exception {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_DEVOPS_ROLE).build();
        final LocalDateTime paidAt = LocalDateTime.of(2026, 2, 20, 15, 30, 0);
        final var request = """
                {
                    "externalInvoiceId": "external_45",
                    "paidAt": "2026-02-20T15:30:00"
                }
                """;

        mockMvc.perform(post("/test-api/events/pajarinvoicepaid").with(authentication(jeapAuthenticationToken))
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isNoContent());

        verify(markInvoiceAsPaidUseCase).process("external_45", paidAt);
    }

    @Test
    void whenRoleIsMissing_thenReturnForbidden() throws Exception {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().build();
        final var request = """
                {
                    "externalInvoiceId": "external_45"
                }
                """;

        mockMvc.perform(post("/test-api/events/pajarinvoicepaid").with(authentication(jeapAuthenticationToken))
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isForbidden());
    }
}

