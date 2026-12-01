package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.countries;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetCountriesQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashSet;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetCountriesUiRestControllerIT extends ITBase {

    private static final String API_PATH = "/ui-api/countries";

    private static final SemanticApplicationRole BILLING_READ_ROLE_TENANT_BAZG = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("BAZG")
            .resource("billing")
            .operation("read")
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetCountriesQuery getCountriesQuery;

    @Test
    void getCountries_whenBillingReadRole_thenReturnOkWithCountryCodesFromQuery() throws Exception {
        when(getCountriesQuery.getAllCountryCodes()).thenReturn(new LinkedHashSet<>(List.of("CH", "DE", "FR")));
        final JeapAuthenticationToken authentication = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_READ_ROLE_TENANT_BAZG)
                .build();

        mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(content().json("[\"CH\",\"DE\",\"FR\"]", true));
    }

    @Test
    void getCountries_whenMissingBillingReadRole_thenReturnForbidden() throws Exception {
        final JeapAuthenticationToken authentication = JeapAuthenticationTestTokenBuilder.create()
                .build();

        mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                .andExpect(status().isForbidden());
    }
}
