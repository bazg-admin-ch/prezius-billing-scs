package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.search;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SearchInvoicesUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class SearchInvoicesUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchInvoicesUseCase searchInvoicesUseCase;

    private static final SemanticApplicationRole BILLING_READ_ROLE = SemanticApplicationRole.builder()
                                                                                            .system("prezius")
                                                                                            .resource("billing")
                                                                                            .operation("read")
                                                                                            .build();
    private static final String API_PATH = "/ui-api/invoices";

    @Test
    void whenRightRoleAndWithoutFilterAndSearchString_thenReturnStatusOkAndExpectedBody() {
        final String expectedResponseBody = TestFileUtils.readResponseJson("search_invoices.json");
        when(searchInvoicesUseCase.search(any())).thenReturn(generateInvoiceDetailsList());

        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH).with(authentication(authentication)))
                        .andExpect(status().isOk())
                        .andExpect(content().json(expectedResponseBody));

        });

        final var argumentCaptor = ArgumentCaptor.forClass(SearchInvoicesUseCase.Input.class);
        verify(searchInvoicesUseCase).search(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().businessIdSearchString()).isBlank();
        assertThat(argumentCaptor.getValue().filter().categories()).isEmpty();
        assertThat(argumentCaptor.getValue().authorizationInfo().allowedBusinessPartners()).isEqualTo(List.of("1234"));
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

        verify(searchInvoicesUseCase, never()).search(any());
    }

    @Test
    void whenCalledWithSearchParameterWithPhrasePrefix_thenPrefixIsStrippedBeforeCallingUseCase() {
        when(searchInvoicesUseCase.search(any())).thenReturn(List.of());

        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH)
                            .param("search", "phrase$260211-PMIS-02-631202")
                            .with(authentication(authentication)))
                        .andExpect(status().isOk());
        });

        final var argumentCaptor = ArgumentCaptor.forClass(SearchInvoicesUseCase.Input.class);
        verify(searchInvoicesUseCase).search(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().businessIdSearchString()).isEqualTo("260211-PMIS-02-631202");
    }

    @Test
    void whenCalledWithSearchParameterWithoutPhrasePrefix_thenSearchStringIsPassedAsIsToUseCase() {
        when(searchInvoicesUseCase.search(any())).thenReturn(List.of());

        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH)
                            .param("search", "631202")
                            .with(authentication(authentication)))
                        .andExpect(status().isOk());
        });

        final var argumentCaptor = ArgumentCaptor.forClass(SearchInvoicesUseCase.Input.class);
        verify(searchInvoicesUseCase).search(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().businessIdSearchString()).isEqualTo("631202");
    }

    @Test
    void whenCalledWithFilterParameter_thenFilterIsDeserialized() {
        final String filterParam = "officeName$CFEC|creationDate$2026-02-03T23:00:00.000Z§2026-03-05T23:00:00.000Z";
        when(searchInvoicesUseCase.search(any())).thenReturn(List.of());

        final JeapAuthenticationToken authentication = createAuthenticationForBpRoles(BILLING_READ_ROLE);
        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(API_PATH)
                            .param("filter", filterParam)
                            .with(authentication(authentication)))
                        .andExpect(status().isOk());
        });

        final var argumentCaptor = ArgumentCaptor.forClass(SearchInvoicesUseCase.Input.class);
        verify(searchInvoicesUseCase).search(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().filter().categories()).hasSize(2);
        
        // Assert first category (officeName)
        var category0 = argumentCaptor.getValue().filter().categories().get(0);
        assertThat(category0.category()).isEqualTo("officeName");
        assertThat(category0.items()).containsExactly("CFEC");
        
        // Assert second category (creationDate)
        var category1 = argumentCaptor.getValue().filter().categories().get(1);
        assertThat(category1.category()).isEqualTo("creationDate");
        assertThat(category1.items()).containsExactly("2026-02-03T23:00:00.000Z", "2026-03-05T23:00:00.000Z");
    }

    private JeapAuthenticationToken createAuthenticationForBpRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("1234", userroles).build();
    }

    private JeapAuthenticationToken createAuthenticationForUserRoles(final SemanticApplicationRole... userroles) {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(userroles).build();
    }

    private List<SearchInvoicesUseCase.OutputItem> generateInvoiceDetailsList() {
        final var invoiceItem1OfInvoice1 = InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .id(UUID.fromString("8ff8579d-f53d-48a6-80ca-8dccff4f68d6"))
                        .billableBusinessId("240724-PMHM-09-334052")
                        .billableId(UUID.fromString("4af56438-2238-4628-9ccb-3087a05550dc"))
                        .billing(BillingGenerator.generateForHallmarkingWithCustomTotalCosts(b -> b.totalCostWithVat(BigDecimal.valueOf(29))))
                                                                                      );
        final var invoiceItem2OfInvoice1 = InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .id(UUID.fromString("cda55100-e0f8-42a9-8db8-5663239c9df7"))
                        .billableBusinessId("240724-PMAN-05-884059")
                        .billableId(UUID.fromString("dc1eb57e-725c-4dd8-b201-8791b48620dd"))
                        .billing(BillingGenerator.generateForAnalysisWithCustomTotalCosts(b -> b.totalCostWithVat(BigDecimal.valueOf(32))))
                                                                                      );
        final var invoice1 = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.fromString("6404249e-9022-4b8a-87f3-f70d674798f7"))
                        .businessId("240726-PMIS-09-575706")
                        .office(ControlOffice.CDFC)
                        .creationDate(LocalDateTime.of(2024, 7, 26, 0, 0, 0))
                        .invoiceItems(List.of(invoiceItem1OfInvoice1, invoiceItem2OfInvoice1)));
        final var invoiceItem1OfInvoice2 = InvoiceItemGenerator.generateForHallmarking(
                i -> i
                        .id(UUID.fromString("f889ffb7-3b5f-4b00-b62c-230f1ec1b7b3"))
                        .billableBusinessId("240726-PMHM-05-386432")
                        .billableId(UUID.fromString("5cbf3b4b-2d59-4f55-86e9-c576867d8087"))
                        .billing(BillingGenerator.generateForHallmarkingWithCustomTotalCosts(b -> b.totalCostWithVat(BigDecimal.valueOf(131.5))))
                                                                                      );
        final var invoice2 = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.fromString("a0a0d02d-06b5-484d-8014-9035635af9b7"))
                        .businessId("240726-PMIS-05-495936")
                        .office(ControlOffice.CFEC)
                        .creationDate(LocalDateTime.of(2024, 7, 26, 0, 0, 0))
                        .invoiceItems(List.of(invoiceItem1OfInvoice2)));
        final var businessPartner1 = businessPartnerGenerator.generate(bp -> bp.id("1000131701").name("Marlène Francine Bouverot"));
        final var intermediaryBusinessPartner1 = businessPartnerGenerator.generate(bp -> bp.id("1000131879").name("Intermediary Company"));
        final var businessPartner2 = businessPartnerGenerator.generate(bp -> bp.id("1000078060").name("KUMECHANIK GmbH"));

        return List.of(
                SearchInvoicesUseCase.OutputItem.of(invoice1, businessPartner1, intermediaryBusinessPartner1, "https://chartera-output.ch/invoice/123"),
                SearchInvoicesUseCase.OutputItem.of(invoice2, businessPartner2, null, "https://chartera-output.ch/invoice/456")
                      );
    }
}
