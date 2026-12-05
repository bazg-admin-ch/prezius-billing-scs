package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.manual;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.togglz.core.context.FeatureContext;
import org.togglz.core.repository.FeatureState;

import static ch.admin.bazg.prezius.billing.config.FeatureFlags.DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GenerateManualInvoiceItemRestControllerWithStorageIT extends ITBase {

    private static final String API_PATH = "/ui-api/manual-invoice-items";
    private static final String BUSINESS_PARTNER_ID = "1000143862";

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE_TENANT_NE = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("NE")
            .resource("billing")
            .operation("update")
            .build();

    private static final SemanticApplicationRole BILLING_UPDATE_ROLE_TENANT_BAZG = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("BAZG")
            .resource("billing")
            .operation("update")
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @BeforeEach
    void setUp() {
        restoreFeatureFlag();
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
    }

    @AfterEach
    void restoreFeatureFlag() {
        FeatureContext.getFeatureManager().setFeatureState(new FeatureState(DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION, true));
    }

    @Test
    void createManualInvoiceItem_whenBazgEmployeeWithBiecOffice_thenReturnNoContentAndStoreInvoiceWithBiecOffice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_BAZG)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody("BIEC", "HALLMARKING")))
                .andExpect(status().isNoContent());

        final Invoice storedInvoice = invoiceRepository.findAll().getFirst();
        assertThat(storedInvoice.getOffice()).isEqualTo(ControlOffice.BIEC);
        assertThat(storedInvoice.getBillableKind()).isEqualTo(BillableKind.MANUAL);
        assertThat(storedInvoice.getBusinessId()).matches("^\\d{6}-PMIS-02-\\d{6}$");
    }

    @Test
    void createManualInvoiceItem_whenNeEmployeeWithOfficeOtherThanCdfc_thenReturnUnprocessableEntityAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody("BIEC", "HALLMARKING")))
                .andExpect(status().isUnprocessableEntity());

        assertThat(invoiceRepository.findAll()).isEmpty();
        assertThat(invoiceItemRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenNeEmployeeWithPositionOtherThanHallmarking_thenReturnUnprocessableEntityAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody("CDFC", "OTHER_SERVICES_NO_VAT")))
                .andExpect(status().isUnprocessableEntity());

        assertThat(invoiceRepository.findAll()).isEmpty();
        assertThat(invoiceItemRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenNeEmployeeWithExternalRecipient_thenReturnNoContentAndStoreInvoiceWithExternalRecipient() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("CDFC", "Max Muster", "CH", "de", null)))
                .andExpect(status().isNoContent());

        final Invoice storedInvoice = invoiceRepository.findAll().getFirst();
        assertThat(storedInvoice.getBusinessPartnerId()).isNull();
        assertThat(storedInvoice.hasExternalRecipient()).isTrue();
        assertThat(storedInvoice.getExternalRecipient().getName()).isEqualTo("Max Muster");
        assertThat(storedInvoice.getExternalRecipient().getAddressStreet()).isEqualTo("Bahnhofstrasse");
        assertThat(storedInvoice.getExternalRecipient().getAddressNumber()).isEqualTo("12a");
        assertThat(storedInvoice.getExternalRecipient().getAddressZipCode()).isEqualTo("3003");
        assertThat(storedInvoice.getExternalRecipient().getAddressCity()).isEqualTo("Bern");
        assertThat(storedInvoice.getExternalRecipient().getAddressCountry()).isEqualTo("CH");
        assertThat(storedInvoice.getExternalRecipient().getCorrespondenceLanguage()).isEqualTo("de");
        assertThat(invoiceItemRepository.findAll().getFirst().getBusinessPartnerId()).isNull();
    }

    @Test
    void createManualInvoiceItem_whenBothBusinessPartnerIdAndExternalRecipient_thenReturnUnprocessableEntityAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("CDFC", "Max Muster", "CH", "de", BUSINESS_PARTNER_ID)))
                .andExpect(status().isUnprocessableEntity());

        assertThat(invoiceRepository.findAll()).isEmpty();
        assertThat(invoiceItemRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenNeitherBusinessPartnerIdNorExternalRecipient_thenReturnUnprocessableEntityAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billableBusinessId": "MANUAL-2025-001",
                                  "controlOffice": "CDFC",
                                  "positions": [
                                    {
                                      "feeRubric": "HALLMARKING",
                                      "costNoVat": 150.0
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isUnprocessableEntity());

        assertThat(invoiceRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenExternalRecipientHasUnknownCountryCode_thenReturnUnprocessableEntityAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("CDFC", "Max Muster", "XX", "de", null)))
                .andExpect(status().isUnprocessableEntity());

        assertThat(invoiceRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenExternalRecipientHasUnsupportedCorrespondenceLanguage_thenReturnUnprocessableEntityAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("CDFC", "Max Muster", "CH", "es", null)))
                .andExpect(status().isUnprocessableEntity());

        assertThat(invoiceRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenExternalRecipientNameExceedsMaxLength_thenReturnUnprocessableEntityAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("CDFC", "A".repeat(41), "CH", "de", null)))
                .andExpect(status().isUnprocessableEntity());

        assertThat(invoiceRepository.findAll()).isEmpty();
    }

    @Test
    void givenFeatureDisabled_whenCreatingExternalBazgInvoice_thenReturnConflictAndStoreNoInvoice() throws Exception {
        FeatureContext.getFeatureManager().setFeatureState(new FeatureState(DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION, false));
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_BAZG)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("BIEC", "Max Muster", "CH", "de", null)))
                .andExpect(status().isConflict());

        assertThat(invoiceRepository.findAll()).isEmpty();
        assertThat(invoiceItemRepository.findAll()).isEmpty();
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @Test
    void givenExternalBazgRecipient_whenCreatingInvoice_thenReturnNoContentAndStoreRecipient() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_BAZG)
                .build();

        mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("BIEC", "Max Muster", "CH", "de", null)))
                .andExpect(status().isNoContent());

        assertThat(invoiceRepository.count()).isEqualTo(1);
    }

    @Test
    void createManualInvoiceItem_whenExternalRecipientMissingRequiredField_thenReturnBadRequestAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billableBusinessId": "MANUAL-2025-001",
                                  "controlOffice": "CDFC",
                                  "positions": [
                                    {
                                      "feeRubric": "HALLMARKING",
                                      "costNoVat": 150.0
                                    }
                                  ],
                                  "externalRecipient": {
                                    "name": "Max Muster",
                                    "addressStreet": "Bahnhofstrasse",
                                    "zipCode": "3003",
                                    "city": "Bern",
                                    "countryCode": "CH",
                                    "correspondenceLanguage": "de"
                                  }
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertThat(invoiceRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenExternalRecipientWithoutZipCode_thenReturnBadRequestAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billableBusinessId": "MANUAL-2025-001",
                                  "controlOffice": "CDFC",
                                  "positions": [
                                    {
                                      "feeRubric": "HALLMARKING",
                                      "costNoVat": 150.0
                                    }
                                  ],
                                  "externalRecipient": {
                                    "name": "Max Muster",
                                    "addressStreet": "Bahnhofstrasse",
                                    "addressStreetNumber": "12a",
                                    "city": "Bern",
                                    "countryCode": "CH",
                                    "correspondenceLanguage": "de"
                                  }
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertThat(invoiceRepository.findAll()).isEmpty();
    }

    @Test
    void createManualInvoiceItem_whenExternalRecipientCountryCodeIsMalformed_thenReturnBadRequestAndStoreNoInvoice() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(BILLING_UPDATE_ROLE_TENANT_NE)
                .build();

        this.mockMvc.perform(post(API_PATH)
                        .with(authentication(authenticationToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalRecipientRequestBody("CDFC", "Max Muster", "CHE", "de", null)))
                .andExpect(status().isBadRequest());

        assertThat(invoiceRepository.findAll()).isEmpty();
    }

    private String externalRecipientRequestBody(final String controlOffice, final String name, final String countryCode,
                                                final String correspondenceLanguage, final String businessPartnerId) {
        final String businessPartnerIdField = businessPartnerId == null ? "" : "\"businessPartnerId\": \"%s\",\n".formatted(businessPartnerId);
        return """
                {
                  %s
                  "billableBusinessId": "MANUAL-2025-001",
                  "controlOffice": "%s",
                  "positions": [
                    {
                      "feeRubric": "HALLMARKING",
                      "costNoVat": 150.0
                    }
                  ],
                  "externalRecipient": {
                    "name": "%s",
                    "addressStreet": "Bahnhofstrasse",
                    "addressStreetNumber": "12a",
                    "zipCode": "3003",
                    "city": "Bern",
                    "countryCode": "%s",
                    "correspondenceLanguage": "%s"
                  }
                }
                """.formatted(businessPartnerIdField, controlOffice, name, countryCode, correspondenceLanguage);
    }

    private String requestBody(final String controlOffice, final String feeRubric) {
        return """
                {
                  "businessPartnerId": "%s",
                  "billableBusinessId": "MANUAL-2025-001",
                  "controlOffice": "%s",
                  "positions": [
                    {
                      "feeRubric": "%s",
                      "costNoVat": 150.0
                    }
                  ]
                }
                """.formatted(BUSINESS_PARTNER_ID, controlOffice, feeRubric);
    }
}
