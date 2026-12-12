package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.positions;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetManualInvoicePositionsQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetManualInvoicePositionsUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetManualInvoicePositionsQuery getManualInvoicePositionsQuery;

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

    private static final String URI_TEMPLATE = "/ui-api/invoices/%s/positions";

    @Test
    void givenAuthorizedUserAndManualInvoiceExists_whenGettingPositions_thenReturn200() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final UUID positionId1 = UUID.randomUUID();
        final UUID positionId2 = UUID.randomUUID();

        when(getManualInvoicePositionsQuery.query(eq(invoiceId), any())).thenReturn(
                new GetManualInvoicePositionsQuery.Output(
                        2L,
                        List.of(
                                new GetManualInvoicePositionsQuery.Output.Position(
                                        positionId1, FeeRubric.HALLMARKING, new BigDecimal("100.00"), new BigDecimal("100.00")),
                                new GetManualInvoicePositionsQuery.Output.Position(
                                        positionId2, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("50.00"), new BigDecimal("50.00"))
                        )
                )
        );

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        final String expectedJson = """
                {
                  "invoiceVersion": 2,
                  "positions": [
                    {
                      "positionId": "%s",
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 100.00,
                      "costWithVat": 100.00
                    },
                    {
                      "positionId": "%s",
                      "feeRubric": "OTHER_SERVICES_NO_VAT",
                      "costNoVat": 50.00,
                      "costWithVat": 50.00
                    }
                  ]
                }
                """.formatted(positionId1, positionId2);

        mockMvc.perform(get(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().json(expectedJson));
    }

    @Test
    void givenUnknownInvoiceId_whenGettingPositions_thenReturn404() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        when(getManualInvoicePositionsQuery.query(eq(invoiceId), any()))
                .thenThrow(new InvoiceByIdNotFoundException(invoiceId));

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(get(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenNonManualInvoice_whenGettingPositions_thenReturn409() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        when(getManualInvoicePositionsQuery.query(eq(invoiceId), any()))
                .thenThrow(new CannotCorrectNonManualInvoiceException("INV-1", BillableKind.ORDER));

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(get(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void givenInvoiceBelongsToOtherTenant_whenGettingPositions_thenReturn403() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        when(getManualInvoicePositionsQuery.query(eq(invoiceId), any()))
                .thenThrow(new AccessDeniedException("not allowed"));

        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(get(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenUserWithNoRoles_whenGettingPositions_thenReturn403() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .build();

        mockMvc.perform(get(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(getManualInvoicePositionsQuery, never()).query(any(), any());
    }

    @Test
    void givenBusinessPartnerUserWithBillingCorrectRole_whenGettingPositions_thenReturn403() throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("1000345", BILLING_CORRECT_ROLE)
                .build();

        mockMvc.perform(get(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(getManualInvoicePositionsQuery, never()).query(any(), any());
    }

    @ParameterizedTest
    @MethodSource("rolesWithoutBillingCorrect")
    void givenUserWithoutBillingCorrectRole_whenGettingPositions_thenReturn403(final SemanticApplicationRole role) throws Exception {
        final UUID invoiceId = UUID.randomUUID();
        final JeapAuthenticationToken authToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(role)
                .build();

        mockMvc.perform(get(URI_TEMPLATE.formatted(invoiceId))
                        .with(authentication(authToken))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(getManualInvoicePositionsQuery, never()).query(any(), any());
    }

    private static Stream<SemanticApplicationRole> rolesWithoutBillingCorrect() {
        return Stream.of(BILLING_UPDATE_ROLE, BILLING_READ_ROLE);
    }
}
