package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.businesspartners;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetBusinessPartnersQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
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

import java.util.List;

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
class GetBusinessPartnersUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetBusinessPartnersQuery getBusinessPartnersQuery;


    private static final String API_PATH = "/api/ui/businesspartners";

    private static final SemanticApplicationRole BILLING_READ_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("billing")
            .operation("read")
            .build();

    @Test
    void whenCalled_thenReturnListOfBusinessPartners() {
        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        String expectedResponseBody = TestFileUtils.readResponseJson("get-business-partners.json");

        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("bp1").name("Name")));

        when(getBusinessPartnersQuery.getBusinessPartners(any())).thenReturn(List.of(businessPartnerGenerator.generate(bp -> bp.id("bp1").name("Name"))));
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expectedResponseBody));

        });
    }

    @Test
    void getAll_whenValidRequest_thenStatusOk() {
        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        when(this.getBusinessPartnersQuery.getBusinessPartners(any())).thenReturn(
                List.of(businessPartnerGenerator.generate(bp -> bp.id("bp1").name("Name"))));

        final String expectedJsonResponse = """
                [ {
                  "id" : "bp1",
                  "name" : "Name"
                } ]
                """;

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expectedJsonResponse))
                    .andReturn().getResponse();
        });

        verify(this.getBusinessPartnersQuery).getBusinessPartners(new AuthorizationInfo(true, List.of(), List.of()));
    }
    
    private JeapAuthenticationToken createAuthenticationForBpRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(userroles).build();
    }
}