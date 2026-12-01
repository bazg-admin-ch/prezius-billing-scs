package ch.admin.bazg.prezius.billing.adapter.in.rest.test.events;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelExpiredInvoicesUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class TriggerExpiredInvoiceCancellationTestRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CancelExpiredInvoicesUseCase cancelExpiredInvoicesUseCase;

    private static final SemanticApplicationRole PREZIUS_DEVOPS_ROLE = SemanticApplicationRole.builder()
                                                                                                    .system("prezius")
                                                                                                    .resource("errorhandling")
                                                                                                    .operation("retry")
                                                                                                    .build();

    @Test
    void whenTriggerExpiredInvoiceCancellationEndpointIsCalled_thenUseCaseIsInvoked() throws Exception {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_DEVOPS_ROLE).build();

        mockMvc.perform(post("/test-api/events/trigger-expired-invoice-cancellation").with(authentication(jeapAuthenticationToken)))
                .andExpect(status().isAccepted());

        verify(cancelExpiredInvoicesUseCase).process();
    }

    @Test
    void whenRoleIsMissing_thenReturnForbidden() throws Exception {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().build();

        mockMvc.perform(post("/test-api/events/trigger-expired-invoice-cancellation").with(authentication(jeapAuthenticationToken)))
                .andExpect(status().isForbidden());
    }
}

