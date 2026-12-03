package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.cancel;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelSingleInvoiceUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectPendingSalesOrderException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceStatusTransitionNotAllowedException;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class CancelInvoiceTransitionUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CancelSingleInvoiceUseCase cancelSingleInvoiceUseCase;

    private static final SemanticApplicationRole BILLING_CORRECT_ROLE = SemanticApplicationRole.builder()
                                                                                              .system("prezius")
                                                                                              .resource("billing")
                                                                                              .operation("correct")
                                                                                              .build();

    private static final SemanticApplicationRole BILLING_READ_ROLE = SemanticApplicationRole.builder()
                                                                                             .system("prezius")
                                                                                             .resource("billing")
                                                                                             .operation("read")
                                                                                             .build();

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE = SemanticApplicationRole.builder()
                                                                                              .system("prezius")
                                                                                              .resource("billing")
                                                                                              .operation("update")
                                                                                              .build();

    private static final String URI_TEMPLATE = "/ui-api/invoices/%s/cancel-transition";

    @Test
    void whenInvoiceIsSuccessfullyCanceled_thenReturn204() {
        final UUID invoiceId = UUID.randomUUID();
        doNothing().when(cancelSingleInvoiceUseCase).processByInvoiceId(any(), any(), any());
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                    .withUserRoles(BILLING_CORRECT_ROLE)
                                                                                    .build();

        assertDoesNotThrow(() -> mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                                                         .with(authentication(authToken))
                                                         .contentType(MediaType.APPLICATION_JSON)
                                                         .content("{\"reason\": \"test reason\"}"))
                                        .andExpect(status().isNoContent()));
    }

    @Test
    void whenInvoiceIsNotManual_thenReturn409() {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new CannotCorrectNonManualInvoiceException("INV-1", BillableKind.ORDER))
                .when(cancelSingleInvoiceUseCase).processByInvoiceId(any(), any(), any());
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                    .withUserRoles(BILLING_CORRECT_ROLE)
                                                                                    .build();

        assertDoesNotThrow(() -> mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                                                         .with(authentication(authToken))
                                                         .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isConflict()));
    }

    @Test
    void whenInvoiceBelongsToOtherTenant_thenReturn403() {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new AccessDeniedException("not allowed"))
                .when(cancelSingleInvoiceUseCase).processByInvoiceId(any(), any(), any());
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                    .withUserRoles(BILLING_CORRECT_ROLE)
                                                                                    .build();

        assertDoesNotThrow(() -> mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                                                         .with(authentication(authToken))
                                                         .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isForbidden()));
    }

    @Test
    void whenInvoiceIsAlreadyCanceled_thenReturn409() {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new InvoiceStatusTransitionNotAllowedException(invoiceId, InvoiceStatus.CANCELED, InvoiceStatus.CANCELED))
                .when(cancelSingleInvoiceUseCase).processByInvoiceId(any(), any(), any());
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                    .withUserRoles(BILLING_CORRECT_ROLE)
                                                                                    .build();

        assertDoesNotThrow(() -> mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                                                         .with(authentication(authToken))
                                                         .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isConflict()));
    }

    @Test
    void whenCorrectionIsStillPending_thenReturn409() {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new CannotCorrectPendingSalesOrderException("INV-1"))
                .when(cancelSingleInvoiceUseCase).processByInvoiceId(any(), any(), any());
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                    .withUserRoles(BILLING_CORRECT_ROLE)
                                                                                    .build();

        assertDoesNotThrow(() -> mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                                                         .with(authentication(authToken))
                                                         .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isConflict()));
    }

    @ParameterizedTest
    @MethodSource("rolesWithoutBillingCorrect")
    void whenUserWithoutBillingCorrectRole_thenReturn403(final SemanticApplicationRole role) {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                    .withUserRoles(role)
                                                                                    .build();

        assertDoesNotThrow(() -> mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                                                         .with(authentication(authToken))
                                                         .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isForbidden()));

        verify(cancelSingleInvoiceUseCase, never()).processByInvoiceId(any(), any(), any());
    }

    @Test
    void whenBusinessPartnerUserWithBillingCorrectRole_thenReturn403() {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                    .withBusinessPartnerRoles("1000345", BILLING_CORRECT_ROLE)
                                                                                    .build();

        assertDoesNotThrow(() -> mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                                                         .with(authentication(authToken))
                                                         .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isForbidden()));

        verify(cancelSingleInvoiceUseCase, never()).processByInvoiceId(any(), any(), any());
    }

    private static Stream<SemanticApplicationRole> rolesWithoutBillingCorrect() {
        return Stream.of(BILLING_UPDATE_ROLE, BILLING_READ_ROLE);
    }
}
