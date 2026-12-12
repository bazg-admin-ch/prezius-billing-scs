package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.correct;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CorrectManualInvoiceUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.FeeRubricNotAllowedForInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceVersionConflictException;
import ch.admin.bazg.prezius.billing.domain.exception.ManualBillingPositionNotFoundException;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class CorrectManualInvoiceUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CorrectManualInvoiceUseCase correctManualInvoiceUseCase;

    private static final SemanticApplicationRole BILLING_CORRECT_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("billing")
            .operation("correct")
            .build();

    private static final SemanticApplicationRole BILLING_CORRECT_ROLE_TENANT_NE = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("NE")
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

    private static final String URI_TEMPLATE = "/ui-api/invoices/%s/corrections";

    @Test
    void givenAuthorizedUserAndValidRequest_whenCorrectingManualInvoice_thenReturn202() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final UUID positionId = UUID.randomUUID();
        doNothing().when(correctManualInvoiceUseCase).process(any());

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles("prezius_@billing_#correct")
                .build();

        final String requestJson = """
                {
                  "invoiceVersion": 1,
                  "updatedPositions": [
                    {
                      "positionId": "%s",
                      "costNoVat": 80.00
                    }
                  ],
                  "newPositions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 25.00
                    }
                  ]
                }
                """.formatted(positionId);

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isAccepted());

        final ArgumentCaptor<CorrectManualInvoiceUseCase.Input> inputCaptor =
                ArgumentCaptor.forClass(CorrectManualInvoiceUseCase.Input.class);
        verify(correctManualInvoiceUseCase).process(inputCaptor.capture());
        assertThat(inputCaptor.getValue().invoiceId()).isEqualTo(invoiceId);
        assertThat(inputCaptor.getValue().invoiceVersion()).isEqualTo(1L);
        assertThat(inputCaptor.getValue().updatedPositions()).containsExactly(
                new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(positionId, new BigDecimal("80.00")));
        assertThat(inputCaptor.getValue().newPositions()).containsExactly(
                new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("25.00")));
        assertThat(inputCaptor.getValue().isBazgEmployee()).isTrue();
    }

    @Test
    void givenVersionConflict_whenCorrectingManualInvoice_thenReturn409() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new InvoiceVersionConflictException(1L, 2L))
                .when(correctManualInvoiceUseCase).process(any());

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isConflict());
    }

    @Test
    void givenNonManualInvoice_whenCorrectingManualInvoice_thenReturn409() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new CannotCorrectNonManualInvoiceException("INV-1", BillableKind.ORDER))
                .when(correctManualInvoiceUseCase).process(any());

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isConflict());
    }

    @Test
    void givenUnknownInvoiceId_whenCorrectingManualInvoice_thenReturn404() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new InvoiceByIdNotFoundException(invoiceId))
                .when(correctManualInvoiceUseCase).process(any());

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenUnknownPositionId_whenCorrectingManualInvoice_thenReturn404() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final UUID positionId = UUID.randomUUID();
        doThrow(new ManualBillingPositionNotFoundException(positionId))
                .when(correctManualInvoiceUseCase).process(any());

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenUseCaseValidationFailure_whenCorrectingManualInvoice_thenReturn422() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new ConstraintViolationException("No positions updated or added with changed amounts", Set.of()))
                .when(correctManualInvoiceUseCase).process(any());

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void givenAccessDenied_whenCorrectingManualInvoice_thenReturn403() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new AccessDeniedException("Forbidden"))
                .when(correctManualInvoiceUseCase).process(any());

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenNegativeNewPositionAmount_whenCorrectingManualInvoice_thenReturn422() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();
        final String requestJson = """
                {
                  "invoiceVersion": 1,
                  "updatedPositions": [],
                  "newPositions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": -10.00
                    }
                  ]
                }
                """;

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isUnprocessableEntity());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    @Test
    void givenNegativeUpdatedPositionAmount_whenCorrectingManualInvoice_thenReturn422() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final UUID positionId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();
        final String requestJson = """
                {
                  "invoiceVersion": 1,
                  "updatedPositions": [
                    {
                      "positionId": "%s",
                      "costNoVat": -5.00
                    }
                  ],
                  "newPositions": []
                }
                """.formatted(positionId);

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isUnprocessableEntity());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    @Test
    void givenZeroNewPositionAmount_whenCorrectingManualInvoice_thenReturn422() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();
        final String requestJson = """
                {
                  "invoiceVersion": 1,
                  "updatedPositions": [],
                  "newPositions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 0.00
                    }
                  ]
                }
                """;

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isUnprocessableEntity());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    @Test
    void givenMissingInvoiceVersion_whenCorrectingManualInvoice_thenReturn422() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();
        final String requestJson = """
                {
                  "updatedPositions": [],
                  "newPositions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 10.00
                    }
                  ]
                }
                """;

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isUnprocessableEntity());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    @Test
    void givenMalformedRequestBody_whenCorrectingManualInvoice_thenReturn400() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    @Test
    void givenOptimisticLockingFailure_whenCorrectingManualInvoice_thenReturn409() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new OptimisticLockingFailureException("Invoice was updated concurrently"))
                .when(correctManualInvoiceUseCase).process(any());
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isConflict());
    }

    @Test
    void givenDisallowedFeeRubric_whenCorrectingManualInvoice_thenReturn409() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        doThrow(new FeeRubricNotAllowedForInvoiceException(
                FeeRubric.OTHER_SERVICES_NO_VAT))
                .when(correctManualInvoiceUseCase).process(any());
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isConflict());
    }

    @Test
    void givenNeEmployee_whenCorrectingManualInvoice_thenMapBazgEmployeeAsFalse() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE_TENANT_NE)
                .build();
        final String requestJson = """
                {
                  "invoiceVersion": 1,
                  "updatedPositions": [],
                  "newPositions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 10.00
                    }
                  ]
                }
                """;

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isAccepted());

        final ArgumentCaptor<CorrectManualInvoiceUseCase.Input> inputCaptor =
                ArgumentCaptor.forClass(CorrectManualInvoiceUseCase.Input.class);
        verify(correctManualInvoiceUseCase).process(inputCaptor.capture());
        assertThat(inputCaptor.getValue().isBazgEmployee()).isFalse();
    }

    @ParameterizedTest
    @MethodSource("rolesWithoutBillingCorrect")
    void givenUserWithoutBillingCorrectRole_whenCorrectingManualInvoice_thenReturn403(
            final SemanticApplicationRole role) throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(role)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isForbidden());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    @Test
    void givenBusinessPartnerUserWithBillingCorrectRole_whenCorrectingManualInvoice_thenReturn403() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("1000345", BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isForbidden());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    @Test
    void givenUserWithNoRoles_whenCorrectingManualInvoice_thenReturn403() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .build();

        mockMvc.perform(post(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceVersion\": 1, \"updatedPositions\": [], \"newPositions\": []}"))
                .andExpect(status().isForbidden());

        verify(correctManualInvoiceUseCase, never()).process(any());
    }

    private static Stream<SemanticApplicationRole> rolesWithoutBillingCorrect() {
        return Stream.of(BILLING_UPDATE_ROLE, BILLING_READ_ROLE);
    }
}
