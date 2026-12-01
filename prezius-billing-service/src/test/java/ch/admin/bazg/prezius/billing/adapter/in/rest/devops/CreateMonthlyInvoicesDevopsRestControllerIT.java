package ch.admin.bazg.prezius.billing.adapter.in.rest.devops;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateMonthlyInvoicesUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class CreateMonthlyInvoicesDevopsRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateMonthlyInvoicesUseCase createMonthlyInvoicesUseCase;

    private static final SemanticApplicationRole ERRORHANDLING_RETRY_ROLE = SemanticApplicationRole.builder()
                                                                                            .system("prezius")
                                                                                            .resource("errorhandling")
                                                                                            .operation("retry")
                                                                                            .build();

    private static final String URL = "/api/devops/invoices";

    @Test
    void whenCalledWithCutoffDateTime_thenCallsUseCaseWithCutoffDate() {
        final String url = URL.concat("?cutoffDate=2024-01-15T12:20:36.456Z");

        final JeapAuthenticationToken authentication = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(ERRORHANDLING_RETRY_ROLE).build();

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(url).with(authentication(authentication)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse();
        });

        verify(createMonthlyInvoicesUseCase).processUntilCutoffDate(LocalDateTime.of(2024, 1, 15, 12, 20, 36, 456000000));
    }

    @Test
    void whenCalledWithoutCutoffDateTime_thenCallsUseCaseWithCutoffDate() {

        final JeapAuthenticationToken authentication = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(ERRORHANDLING_RETRY_ROLE).build();

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(URL).with(authentication(authentication)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse();
        });

        final var lastMonthDate = LocalDate.now().minusMonths(1);
        final LocalDate lastDay = Year.of(lastMonthDate.getYear()).atMonth(lastMonthDate.getMonth()).atEndOfMonth();
        verify(createMonthlyInvoicesUseCase).processUntilCutoffDate(
                LocalDateTime.of(lastMonthDate.getYear(),
                                 lastMonthDate.getMonth(),
                                 lastDay.getDayOfMonth(),
                                 22, 0, 0, 0));
    }

    @Test
    void whenCalledWithWrongRole_thenReturn403() {

        final JeapAuthenticationToken authentication = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles("prezius_@errorhandling_#other").build();

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(URL).with(authentication(authentication)))
                        .andExpect(status().isForbidden())
                        .andReturn().getResponse();
        });
    }
}
