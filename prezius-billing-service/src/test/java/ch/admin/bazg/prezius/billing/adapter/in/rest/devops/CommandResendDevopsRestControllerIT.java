package ch.admin.bazg.prezius.billing.adapter.in.rest.devops;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class CommandResendDevopsRestControllerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "1000131417";
    private static final SemanticApplicationRole ERRORHANDLING_RETRY_ROLE = SemanticApplicationRole.builder()
                                                                                                   .system("prezius")
                                                                                                   .resource("errorhandling")
                                                                                                   .operation("retry")
                                                                                                   .build();

    @Autowired
    private MockMvc mockMvc;

    private ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;
    @MockitoBean
    private GetHallmarkingOrderPort getHallmarkingOrderPort;
    @MockitoBean
    private GetAnalysisOrderPort getAnalysisOrderPort;

    private static final String API_URL = "/api/devops/command/producer%s";

    private Invoice rejected(final Invoice invoice) {
        invoice.recordSalesOrderRejected();
        return invoice;
    }

    @Test
    void sendInvoiceCreationCommands_whenInvoicesBusinessIdsExistInBody_thenCallSendInvoiceCreationCommandsWithRightParameters() {
        final String url = API_URL.formatted("/createsalesorder");
        final HallmarkingOrder orderOne = hallmarkingOrderGenerator.generate(o -> o.businessPartnerId(BUSINESS_PARTNER_ID));
        final List<InvoiceItem> invoiceItemsOne = List.of(InvoiceItemGenerator.generateForHallmarking(i -> i.billableId(orderOne.orderId())));
        final Invoice invoiceOne = storageHelper.store(rejected(Invoice.createNewForOrder(false, BUSINESS_PARTNER_ID, null, ControlOffice.BASC, invoiceItemsOne)));
        final List<String> invoiceBusinessIds = List.of(invoiceOne.getId().toString());
        final String requestBody = objectMapper.writeValueAsString(invoiceBusinessIds);
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
        when(getHallmarkingOrderPort.getById(orderOne.orderId())).thenReturn(orderOne);

        final JeapAuthenticationToken authentication = createAuthenticationForUserRoles(ERRORHANDLING_RETRY_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(url).content(requestBody)
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(authentication)))
                    .andExpect(status().isOk());
            final ArgumentCaptor<Invoice> invoiceArgumentCaptor = ArgumentCaptor.forClass(Invoice.class);
            verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(invoiceArgumentCaptor.capture(), any(BusinessPartner.class), eq(null), eq(true), eq(false));
            final Invoice invoice = invoiceArgumentCaptor.getValue();
            assertThat(invoiceOne.getId()).isEqualTo(invoice.getId());
            assertThat(invoiceOne.getInvoiceItems()).hasSameSizeAs(invoice.getInvoiceItems());
            assertThat(invoiceOne.getCreationDate()).isEqualToIgnoringNanos(invoice.getCreationDate());
        });
    }

    @Test
    void sendInvoiceCreationCommands_whenParametersSizeZero_thenReceiveStatus400BadRequest() {
        final String url = API_URL.formatted("/createsalesorder");
        final List<String> invoiceBusinessIds = List.of();
        final String requestBody = objectMapper.writeValueAsString(invoiceBusinessIds);

        final JeapAuthenticationToken authentication = createAuthenticationForUserRoles(ERRORHANDLING_RETRY_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(url).content(requestBody)
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(authentication)))
                    .andExpect(status().isBadRequest());
        });
    }

    @Test
    void sendInvoiceCreationCommands_whenParametersAreBlank_thenReceiveStatus400BadRequest() {
        final String url = API_URL.formatted("/createsalesorder");
        final List<String> invoiceBusinessIds = List.of("", "");
        final String requestBody = objectMapper.writeValueAsString(invoiceBusinessIds);

        final JeapAuthenticationToken authentication = createAuthenticationForUserRoles(ERRORHANDLING_RETRY_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(url).content(requestBody)
                            .contentType(MediaType.APPLICATION_JSON_VALUE)
                            .with(authentication(authentication)))
                    .andExpect(status().isBadRequest());
        });
    }

    @Test
    void sendInvoiceCreationCommands_whenParametersAreNotUUID_thenReceiveStatus400BadRequest() {
        final String url = API_URL.formatted("/createsalesorder");
        final List<String> invoiceBusinessIds = List.of("test1", "test2", "test3");
        final String requestBody = objectMapper.writeValueAsString(invoiceBusinessIds);

        final JeapAuthenticationToken authentication = createAuthenticationForUserRoles(ERRORHANDLING_RETRY_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(post(url).content(requestBody)
                                          .contentType(MediaType.APPLICATION_JSON_VALUE)
                                          .with(authentication(authentication)))
                        .andExpect(status().isBadRequest());
        });
    }


    private JeapAuthenticationToken createAuthenticationForUserRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(userroles).build();
    }
}
