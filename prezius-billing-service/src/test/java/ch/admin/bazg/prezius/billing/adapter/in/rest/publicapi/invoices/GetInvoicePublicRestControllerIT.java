package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.invoices;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetInvoiceByIdQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class GetInvoicePublicRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetInvoiceByIdQuery getInvoiceByIdQuery;

    private static final String API_PATH = "/api/public/invoices/f97df305-c01f-4244-9d04-8dd15f51f89a";

    private static final SemanticApplicationRole BILLING_READ_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("billing")
            .operation("read")
            .build();

    @Test
    void whenCalled_thenReturnOneInvoice() {
        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        String expectedResponseBody = TestFileUtils.readResponseJson("get-invoice.json");

        when(getInvoiceByIdQuery.getById(any())).thenReturn(new GetInvoiceByIdQuery.Output(null, "businessId", null, null, "businessPartnerId",
                null, ControlOffice.ZEMK, null, null));

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expectedResponseBody));

        });

        verify(getInvoiceByIdQuery).getById(any());
    }

    private JeapAuthenticationToken createAuthenticationForBpRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("1234", userroles).build();
    }
}