package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.featureflag;

import ch.admin.bazg.prezius.billing.common.ITBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetFeatureFlagsUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getFeatureFlags_whenFormatIsDefault_thenReturnActualFeatureStates() throws Exception {
        mockMvc.perform(get("/api/ui/features"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"DFEA_4475_CORRECTION_OF_BILLINGS": true,
                        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true,
                        PREZIUS_3_0:  true}
                        """, true));
    }

    @Test
    void getFeatureFlags_whenFormatIsAllEnabled_thenReturnAllTrue() throws Exception {
        mockMvc.perform(get("/api/ui/features?format=ALL_ENABLED"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"DFEA_4475_CORRECTION_OF_BILLINGS": true,
                        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true,
                        PREZIUS_3_0: true}
                        """, true));
    }

    @Test
    void getFeatureFlags_whenFormatIsAllDisabled_thenReturnAllFalse() throws Exception {
        mockMvc.perform(get("/api/ui/features?format=ALL_DISABLED"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"DFEA_4475_CORRECTION_OF_BILLINGS": false,
                        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: false,
                        PREZIUS_3_0: false}
                        """, true));
    }

    @Test
    void getFeatureFlags_whenFormatIsDefaultParameter_thenReturnActualFeatureStates() throws Exception {
        mockMvc.perform(get("/api/ui/features?format=DEFAULT"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"DFEA_4475_CORRECTION_OF_BILLINGS": true,
                        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true,
                        PREZIUS_3_0: true}
                        """, true));
    }
}
