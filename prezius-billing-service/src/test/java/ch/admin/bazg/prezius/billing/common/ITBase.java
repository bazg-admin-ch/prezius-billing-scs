package ch.admin.bazg.prezius.billing.common;

import ch.admin.bazg.prezius.billing.adapter.out.jpa.AnalysisFeeRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.AnalysisPositionFeeRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.HallmarkingFeeRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceItemRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceRepository;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.ComplaintGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFeeGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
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

@ActiveProfiles({TEST, MOCK_MESSAGESENDER, MOCK_JEAPRESTCLIENT, MOCK_JOB_SCHEDULERS, MOCK_KAFKA, MOCK_DATAHUB, MOCK_NOTIFICATION})
@SpringBootTest(classes = ITMockConfiguration.class, properties = {"kafka.enabled=false"})
@Sql(scripts = {"/cleanup.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public abstract class ITBase {

    // Repositories
    @Autowired
    protected HallmarkingFeeRepository hallmarkingFeeRepository;
    @Autowired
    protected InvoiceItemRepository invoiceItemRepository;
    @Autowired
    protected InvoiceRepository invoiceRepository;
    @Autowired
    protected BusinessPartnerRepository businessPartnerRepository;
    @Autowired
    protected AnalysisFeeRepository analysisFeeRepository;
    @Autowired
    protected AnalysisPositionFeeRepository analysisPositionFeeRepository;

    // model generators
    protected final FeeGenerator feeGenerator = new FeeGenerator();
    protected final AnalysisPositionFeeGenerator analysisPositionFeeGenerator = new AnalysisPositionFeeGenerator();
    protected final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();
    protected final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();
    protected final AnalysisOrderGenerator analysisOrderGenerator = new AnalysisOrderGenerator();
    protected final AnalysisPositionGenerator analysisPositionGenerator = new AnalysisPositionGenerator();
    protected final HallmarkingOrderGenerator hallmarkingOrderGenerator = new HallmarkingOrderGenerator();
    protected final ComplaintGenerator complaintGenerator = new ComplaintGenerator();

    @Autowired
    protected StorageHelper storageHelper;

}
