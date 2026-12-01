package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.order;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetOrderIdQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetOrderIdUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetOrderIdQuery getOrderIdQuery;

    private static final SemanticApplicationRole PREZIUS_READ_ROLE = SemanticApplicationRole.builder()
                                                                                            .system("prezius")
                                                                                            .resource("billing")
                                                                                            .operation("read")
                                                                                            .build();

    private static final SemanticApplicationRole PREZIUS_READ_ROLE_TENANT_BAZG = SemanticApplicationRole.builder()
                                                                                                        .system("prezius")
                                                                                                        .resource("billing")
                                                                                                        .tenant("BAZG")
                                                                                                        .operation("read")
                                                                                                        .build();

    private static final SemanticApplicationRole PREZIUS_TEST_ROLE = SemanticApplicationRole.builder()
                                                                                            .system("prezius")
                                                                                            .resource("billing")
                                                                                            .operation("test")
                                                                                            .build();

    private static final String ORDER_BUSINESS_ID = "orderBusinessId";
    private static final OrderType ORDER_TYPE = OrderType.HALLMARKING;
    private static final String URL = "/api/ui/orders/%s/%s/id".formatted(ORDER_TYPE.toString(), ORDER_BUSINESS_ID);

    @Test
    void whenExists_thenReturnStatusOk() {
        final String expectedResponseBody = TestFileUtils.readResponseJson("get_order_id.json");
        final var orderId = UUID.fromString("352175aa-12bb-4122-ab86-1c83f86ce149");
        when(getOrderIdQuery.getByOrderBusinessId(ORDER_TYPE, ORDER_BUSINESS_ID)).thenReturn(orderId);
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", PREZIUS_READ_ROLE)
                .build();

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(URL).with(authentication(authenticationToken)))
                        .andExpect(status().isOk())
                        .andExpect(content().json(expectedResponseBody));
        });
    }

    @Test
    void whenMatchingTenantRole_thenReturnStatusOk() {
        final String expectedResponseBody = TestFileUtils.readResponseJson("get_order_id.json");
        final var orderId = UUID.fromString("352175aa-12bb-4122-ab86-1c83f86ce149");
        when(getOrderIdQuery.getByOrderBusinessId(ORDER_TYPE, ORDER_BUSINESS_ID)).thenReturn(orderId);

        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_READ_ROLE_TENANT_BAZG).build();
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(URL).with(authentication(authenticationToken)))
                        .andExpect(status().isOk())
                        .andExpect(content().json(expectedResponseBody));
        });
    }

    @Test
    void whenMissingRole_thenReturnForbidden() {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                                                                                              .withBusinessPartnerRoles("bp", PREZIUS_TEST_ROLE).build();
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(URL).with(authentication(authenticationToken)))
                        .andExpect(status().isForbidden());
        });
    }

}
