package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.offices;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.common.ITBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class GetControlOfficesUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    private static final String API_PATH = "/api/ui/offices";

    @Test
    void whenCalled_thenReturnListOfOffices() {

        String expectedResponseBody = TestFileUtils.readResponseJson("search_offices.json");

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expectedResponseBody))
                    .andReturn().getResponse();
        });

    }
}