package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.report;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GenerateInvoiceReportManualInvoicesUiRestControllerIT extends ITBase {

    private static final String API_PATH = "/ui-api/invoices/report";
    private static final String MANUAL_FILTER = "billableKind$MANUAL|creationDate$2000-01-01T00:00:00.000Z§2099-12-30T00:00:00.000Z";
    private static final String DATE_FORMAT_PATTERN = "yyyyMMdd";
    private static final long INVOICE_NUMBER_START = 20240000L;

    private static final SemanticApplicationRole BILLING_READ_ROLE_TENANT_NE = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("NE")
            .resource("billing")
            .operation("read")
            .build();

    private static final SemanticApplicationRole BILLING_READ_ROLE_TENANT_BAZG = SemanticApplicationRole.builder()
            .system("prezius")
            .tenant("BAZG")
            .resource("billing")
            .operation("read")
            .build();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private BusinessPartner storedBusinessPartner;

    @BeforeEach
    void setUp() {
        this.storedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("256532")));
    }

    @Test
    void whenSeveralManualInvoicesOfTenantNeWithHallmarkingPositions_thenPositionsAreFetchedInBatches() throws Exception {
        final Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        try {
            storeNeManualInvoiceWithHallmarkingPosition();
            final long statementsForOneInvoice = countPreparedStatementsOfReport(statistics);

            for (int i = 0; i < 4; i++) {
                storeNeManualInvoiceWithHallmarkingPosition();
            }
            final long statementsForFiveInvoices = countPreparedStatementsOfReport(statistics);

            assertThat(statementsForFiveInvoices - statementsForOneInvoice)
                    .as("four additional manual invoices must not each add a separate positions query")
                    .isLessThan(4);
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    @Test
    void whenManualInvoiceOfTenantNeWithHallmarkingPositionsAndManualFilter_thenCsvContainsOnlyHallmarkingLineOfManualInvoice() throws Exception {
        final Invoice manualInvoice = storageHelper.store(generateManualInvoice(ControlOffice.CDFC, List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100")),
                ManualBillingPosition.createNew(2, FeeRubric.HALLMARKING, new BigDecimal("50")),
                ManualBillingPosition.createNew(3, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("30"))
        ), new BigDecimal("180")));
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .office(ControlOffice.CDFC)
                .businessPartnerId(storedBusinessPartner.getId())));

        final List<String> lines = csvLines(getReportCsv(MANUAL_FILTER, BILLING_READ_ROLE_TENANT_NE));

        assertThat(lines).hasSize(1);
        final List<String> columns = List.of(lines.getFirst().split(";", -1));
        final long sequenceNumber = invoiceRepository.findById(manualInvoice.getId()).orElseThrow().getSequenceNumber();
        assertThat(columns.get(0)).isEqualTo(String.valueOf(INVOICE_NUMBER_START + sequenceNumber));
        assertThat(columns.get(2)).isEqualTo(LocalDate.of(2099, 12, 31).format(DateTimeFormatter.ofPattern(DATE_FORMAT_PATTERN)));
        assertThat(columns.get(4)).isEqualTo(manualInvoice.getBusinessId());
        assertThat(new BigDecimal(columns.get(5))).isEqualByComparingTo("180");
        assertThat(columns.get(49)).isEqualTo("3");
        assertThat(new BigDecimal(columns.get(53))).isEqualByComparingTo("150");
    }

    @Test
    void whenManualInvoiceOfTenantNeWithoutHallmarkingPositions_thenCsvIsEmpty() throws Exception {
        storageHelper.store(generateManualInvoice(ControlOffice.CDFC, List.of(
                ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("30"))
        ), new BigDecimal("30")));

        final String csv = getReportCsv(MANUAL_FILTER, BILLING_READ_ROLE_TENANT_NE);

        assertThat(csv).isEmpty();
    }

    @Test
    void whenManualInvoiceOfTenantBazgWithHallmarkingPositions_thenCsvIsEmpty() throws Exception {
        storageHelper.store(generateManualInvoice(ControlOffice.BIEC, List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100"))
        ), new BigDecimal("100")));

        final String csv = getReportCsv(MANUAL_FILTER, BILLING_READ_ROLE_TENANT_BAZG);

        assertThat(csv).isEmpty();
    }

    private void storeNeManualInvoiceWithHallmarkingPosition() {
        storageHelper.store(generateManualInvoice(ControlOffice.CDFC, List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100"))
        ), new BigDecimal("100")));
    }

    private long countPreparedStatementsOfReport(final Statistics statistics) throws Exception {
        statistics.clear();
        getReportCsv(MANUAL_FILTER, BILLING_READ_ROLE_TENANT_NE);
        return statistics.getPrepareStatementCount();
    }

    private Invoice generateManualInvoice(final ControlOffice office, final List<ManualBillingPosition> positions, final BigDecimal totalCostNoVat) {
        final ManualBilling manualBilling = ManualBilling.createNew(positions, totalCostNoVat, totalCostNoVat, Vat.zeroVat());
        return InvoiceGenerator.generate(i -> i
                .billableKind(BillableKind.MANUAL)
                .office(office)
                .businessPartnerId(storedBusinessPartner.getId())
                .intermediaryBusinessPartnerId(null)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(item -> item.billing(manualBilling)))));
    }

    private String getReportCsv(final String filter, final SemanticApplicationRole role) throws Exception {
        final JeapAuthenticationToken authentication = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(role)
                .build();
        final MvcResult asyncStarted = this.mockMvc.perform(get(API_PATH)
                        .param("filter", filter)
                        .with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();

        return this.mockMvc.perform(asyncDispatch(asyncStarted))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private List<String> csvLines(final String csv) {
        return csv.lines().filter(line -> !line.isBlank()).toList();
    }
}
