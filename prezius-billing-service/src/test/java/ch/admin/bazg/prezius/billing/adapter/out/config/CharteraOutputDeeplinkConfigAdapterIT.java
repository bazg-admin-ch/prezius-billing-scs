package ch.admin.bazg.prezius.billing.adapter.out.config;

import ch.admin.bazg.prezius.billing.common.ITMockConfiguration;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_DATAHUB;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_JEAPRESTCLIENT;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_JOB_SCHEDULERS;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_KAFKA;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_MESSAGESENDER;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_NOTIFICATION;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles({TEST, MOCK_MESSAGESENDER, MOCK_JEAPRESTCLIENT, MOCK_JOB_SCHEDULERS, MOCK_KAFKA, MOCK_DATAHUB, MOCK_NOTIFICATION})
@SpringBootTest(classes = ITMockConfiguration.class, properties = {"kafka.enabled=false"})
@Sql(scripts = {"/cleanup.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class CharteraOutputDeeplinkConfigAdapterIT {

    private final CharteraOutputDeeplinkConfigAdapter adapterUnderTest;

    @Test
    void getCostsSummaryDocument_whenInvoiceItemIsFromBazg_thenReturnBazgUrl() {
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(i -> i.billableBusinessId("ORDER_123"));

        assertThat(adapterUnderTest.getCostsSummaryDocument(invoiceItem))
                .isEqualTo("https://test-chartera-output.example.com/output/deeplink/documents?sourceId=ORDER_123&docTypeId=APKZB");
    }

    @Test
    void getCostsSummaryDocument_whenInvoiceItemIsFromNe_thenReturnNeUrl() {
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking(i -> i
                .office(ControlOffice.CDFC)
                .billableBusinessId("ORDER_456"));

        assertThat(adapterUnderTest.getCostsSummaryDocument(invoiceItem))
                .isEqualTo("https://test-chartera-output.example.com/output/deeplink/documents?sourceId=ORDER_456&docTypeId=APKZK");
    }

    @Test
    void getInvoiceDocumentLink_whenInvoiceItem_thenReturnUrl() {
        final var sourceId = "externalInvoiceDocumentId";

        assertThat(adapterUnderTest.getInvoiceDocumentLink(sourceId))
                .isEqualTo("https://test-chartera-output.example.com/output/deeplink/documents?sourceId=externalInvoiceDocumentId");
    }
}
