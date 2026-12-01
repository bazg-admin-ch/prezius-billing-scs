package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.report;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.quadrel.filter.QdFilter;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class GenerateInvoiceReportUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GenerateInvoiceReportUseCase generateInvoiceReportUseCase;

    private static final SemanticApplicationRole BILLING_READ_ROLE = SemanticApplicationRole.builder()
                                                                                            .system("prezius")
                                                                                            .resource("billing")
                                                                                            .operation("read")
                                                                                            .build();
    private static final String API_PATH = "/ui-api/invoices/report";

    @Test
    void whenRightRoleAndWithFilter_thenReturnStatusOk() {
        final LocalDate currentDate = LocalDate.of(2024, 4, 5);
        final var businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("abc")
                        .name("otherName")
                        .addressStreet("interStreet")
                        .addressNumber("112")
                        .addressZipCode("4001")
                        .addressCity("basel")
                        .addressCountry("switzerland")
                        .phoneNumber("0791234567")
                        .email("intercompany@mail.ch")
                                                                     );
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                businessPartner, "1000131418", "companyName"
        );
        when(generateInvoiceReportUseCase.generate(any(), any())).thenReturn(Flux.just(
                new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                        3456, currentDate, "id_123",
                        BigDecimal.valueOf(100), bpInfo,
                        GenerateInvoiceReportUseCase.LineArticle.HALLMARKING, BigDecimal.valueOf(57)
                ),
                        new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                                3456, currentDate, "id_123",
                                BigDecimal.valueOf(100), bpInfo,
                                GenerateInvoiceReportUseCase.LineArticle.PACKING, BigDecimal.valueOf(467)
                        )));

        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        assertDoesNotThrow(() -> {
            var mvcResult = this.mockMvc.perform(get(API_PATH.concat("?filter=businessPartner%241000131417")).with(authentication(authentication)))
                        .andExpect(status().isOk())
                        .andExpect(request().asyncStarted())
                        .andReturn();

            this.mockMvc.perform(asyncDispatch(mvcResult))
                        .andExpect(status().isOk());
        });

        final var qdFilterArgumentCaptor = ArgumentCaptor.forClass(QdFilter.class);
        verify(generateInvoiceReportUseCase).generate(qdFilterArgumentCaptor.capture(), any());
        assertThat(qdFilterArgumentCaptor.getValue().categories()).isNotEmpty();
        assertThat(qdFilterArgumentCaptor.getValue().categories().getFirst().category()).isEqualTo("businessPartner%241000131417");
    }

    @Test
    void whenRightRoleAndWithoutFilterAndSearchString_thenReturnStatusOk() {
        final LocalDate expectedDate = LocalDate.of(2024, 4, 16);
        final var businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("abc")
                        .name("otherName")
                        .addressStreet("interStreet")
                        .addressNumber("112")
                        .addressZipCode("4001")
                        .addressCity("basel")
                        .addressCountry("switzerland")
                        .phoneNumber("0791234567")
                        .email("intercompany@mail.ch")
                                                                     );
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                businessPartner, "1000131418", "companyName"
        );
        when(generateInvoiceReportUseCase.generate(any(), any())).thenReturn(Flux.just(
                new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                        20240284, expectedDate,
                        "invoiceBusinessId", BigDecimal.valueOf(561.30),
                        bpInfo, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                        BigDecimal.valueOf(467)
                ),
                new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                        20240284, expectedDate,
                        "invoiceBusinessId", BigDecimal.valueOf(561.30),
                        bpInfo, GenerateInvoiceReportUseCase.LineArticle.PACKING,
                        BigDecimal.valueOf(467)
                )));

        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        assertDoesNotThrow(() -> {
            var mvcResult = this.mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                        .andExpect(status().isOk())
                        .andExpect(request().asyncStarted())
                        .andReturn();

            this.mockMvc.perform(asyncDispatch(mvcResult))
                        .andExpect(status().isOk());

            String response = mvcResult.getResponse().getContentAsString();

            // Normalize line endings for platform independence
            String normalizedResponse = response.replaceAll("\\r\\n", "\n");
            String expectedContent = "20240284;20;20240416;;invoiceBusinessId;561.3;;;;;1100;;E;1;;;;;;1000131418;;companyName;;;interStreet 112;;4001;basel;;switzerland;E;0791234567;;;;intercompany@mail.ch;;;;;;;;;;;;;1;3;;;1;467;;;467;;;3200;0;0;;;;;;;;;;;;0;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;\n" +
                                     "20240284;20;20240416;;invoiceBusinessId;561.3;;;;;1100;;E;1;;;;;;1000131418;;companyName;;;interStreet 112;;4001;basel;;switzerland;E;0791234567;;;;intercompany@mail.ch;;;;;;;;;;;;;1;4;;;1;467;;;467;;;3200;0;0;;;;;;;;;;;;0;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;\n";
            assertThat(normalizedResponse).isEqualTo(expectedContent);
        });

        verify(generateInvoiceReportUseCase).generate(isNull(), any());
    }

    @Test
    void whenCalledWithoutRole_thenReturnStatusForbidden() {

        final JeapAuthenticationToken authentication = createAuthenticationForUserRoles(SemanticApplicationRole.builder()
                                                                                                               .system("prezius")
                                                                                                               .resource("billing")
                                                                                                               .operation("test")
                                                                                                               .build());
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                        .andExpect(status().isForbidden())
                        .andReturn().getResponse();
        });

        verify(generateInvoiceReportUseCase, never()).generate(any(), any());
    }

    private JeapAuthenticationToken createAuthenticationForBpRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("1234", userroles).build();
    }

    private JeapAuthenticationToken createAuthenticationForUserRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(userroles).build();
    }

}