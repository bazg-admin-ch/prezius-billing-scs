package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarCreateSalesOrderCommand;
import ch.admin.bazg.prezius.billing.application.exception.CorrectionBusinessIdCollisionException;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelExpiredInvoicesUseCase;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelSingleInvoiceUseCase;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CorrectManualInvoiceUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.domainservice.BusinessIdGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationCanceledReferences;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationReference;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.kafka.contract.ContractsValidator;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.AfterCommitMessageSender;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.DeferredMessage;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.DeferredMessageRepository;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.FailedMessageRepository;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.MessageSerializer;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.OutboxTracing;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.ReflectionUtils;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_DATAHUB;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_JEAPRESTCLIENT;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_JOB_SCHEDULERS;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_KAFKA;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_NOTIFICATION;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.TEST;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@ActiveProfiles(value = {TEST, MOCK_JEAPRESTCLIENT, MOCK_JOB_SCHEDULERS, MOCK_KAFKA, MOCK_DATAHUB, MOCK_NOTIFICATION},
        inheritProfiles = false)
@Import(InvoiceCorrectionRetryIT.OutboxTestConfiguration.class)
@Sql(statements = """
        TRUNCATE fee, analysis_position_fee, analysis_fee, analysis_billing_position, billing_position,
        billing, invoice_item, invoice, business_partner, deferred_message, idempotent_processing
        RESTART IDENTITY CASCADE;
        """)
@Testcontainers(disabledWithoutDocker = true)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class InvoiceCorrectionRetryIT extends ITBase {

    private static final String USED_ID = "260330-PMIC-00-999999";
    private static final String FIRST_ID = "260330-PMIC-00-111111";
    private static final String SECOND_ID = "260330-PMIC-00-222222";
    private static final String THIRD_ID = "260330-PMIC-00-333333";

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    private final CancelSingleInvoiceUseCase cancelSingleInvoiceUseCase;
    private final CancelExpiredInvoicesUseCase cancelExpiredInvoicesUseCase;
    private final CorrectManualInvoiceUseCase correctManualInvoiceUseCase;
    private final DeferredMessageRepository deferredMessageRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationContext applicationContext;
    private final PlatformTransactionManager transactionManager;

    @DynamicPropertySource
    static void configurePostgres(final DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> "public");
        registry.add("spring.flyway.locations", () -> "classpath:db/migration/common,classpath:db/migration/postgresql");
    }

    @BeforeEach
    void prepareBusinessPartner() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("1000345")));
    }

    @Test
    void givenCorrectionBusinessIdCollision_whenCancelingSingleInvoice_thenRegenerateAndCommitCorrection() {
        storeUsedCorrectionBusinessId();
        final Invoice invoice = storeInvoice("SAP-ORIGINAL", LocalDate.now().minusDays(1), BillableKind.MANUAL);

        try (final var generator = mockStatic(BusinessIdGenerator.class)) {
            generator.when(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()))
                    .thenReturn(USED_ID, FIRST_ID);

            cancelSingleInvoiceUseCase.processByInvoiceId(invoice.getId(), "Collision recovery", AuthorizationInfo.createCanAccessAll());

            generator.verify(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()), times(2));
        }

        final Invoice updated = assertCancellation(invoice);
        assertThat(updated.getCorrection().getBusinessId()).isEqualTo(FIRST_ID);
        assertThat(updated.getCancelReason()).isEqualTo("Collision recovery");
        assertThat(deferredMessageRepository.findAll()).extracting(DeferredMessage::getTopic)
                .containsExactly(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC);
    }

    @Test
    void givenCorrectionBusinessIdCollision_whenCorrectingManualInvoice_thenRegenerateAndCommitCorrection() {
        storeUsedCorrectionBusinessId();
        final List<ManualBillingPosition> positions = List.of(
                ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00")));
        final ManualBilling manualBilling = ManualBilling.createNew(
                positions, new BigDecimal("100.00"), new BigDecimal("100.00"), Vat.zeroVat());
        final Invoice invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.MANUAL)
                .office(ControlOffice.BAZG)
                .sapSalesOrderId("SAP-CORRECTION")
                .invoiceItems(List.of(InvoiceItemGenerator.generateForManual(b -> b.billing(manualBilling))))));
        final CorrectManualInvoiceUseCase.Input input = new CorrectManualInvoiceUseCase.Input(
                invoice.getId(),
                invoice.getVersion(),
                List.of(new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(
                        positions.getFirst().getId(), new BigDecimal("120.00"))),
                List.of(),
                AuthorizationInfo.createCanAccessAll(),
                true
        );

        try (final var generator = mockStatic(BusinessIdGenerator.class)) {
            generator.when(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()))
                    .thenReturn(USED_ID, FIRST_ID);

            correctManualInvoiceUseCase.process(input);

            generator.verify(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()), times(2));
        }

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            final Invoice corrected = invoiceRepository.findById(invoice.getId()).orElseThrow();
            assertThat(corrected.getCorrection().getBusinessId()).isEqualTo(FIRST_ID);
            assertThat(corrected.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
            assertThat(corrected.getManualBillingPositions().getFirst().getPrice()).isEqualByComparingTo(new BigDecimal("120.00"));
            assertThat(corrected.getCorrection().getPositionCorrectionSnapshot().updatedPositions())
                    .singleElement()
                    .satisfies(position -> {
                        assertThat(position.previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
                        assertThat(position.newAmountWithVat()).isEqualByComparingTo(new BigDecimal("120.00"));
                    });
        });
        assertThat(deferredMessageRepository.findAll()).extracting(DeferredMessage::getTopic)
                .containsExactly(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC);
    }

    @Test
    void givenCorrectionBusinessIdCollision_whenProcessingKafkaMessage_thenRetryTransactionAndIgnoreRedelivery() {
        storeUsedCorrectionBusinessId();
        final Invoice invoice = storeInvoice("SAP-KAFKA", LocalDate.now().minusDays(1));
        final var event = new ApplicationCanceledEventBuilder(invoice.getInvoiceItems().getFirst().getBillableId()).build();

        try (final var generator = mockStatic(BusinessIdGenerator.class)) {
            generator.when(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()))
                    .thenReturn(USED_ID, FIRST_ID);

            processApplicationCanceled(event);
            processApplicationCanceled(event);

            generator.verify(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()), times(2));
        }

        assertThat(assertCancellation(invoice).getCorrection().getBusinessId()).isEqualTo(FIRST_ID);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM idempotent_processing", Integer.class)).isEqualTo(1);
        assertThat(deferredMessageRepository.findAll()).extracting(DeferredMessage::getTopic)
                .containsExactly(PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC);
    }

    @Test
    void givenCollisionLaterInExpiryBatch_whenProcessing_thenRetryWholeBatchWithoutDuplicateMessages() {
        storeUsedCorrectionBusinessId();
        final Invoice first = storeInvoice("SAP-FIRST", LocalDate.now().minusDays(1));
        final Invoice second = storeInvoice("SAP-SECOND", LocalDate.now().minusDays(1));

        try (final var generator = mockStatic(BusinessIdGenerator.class)) {
            generator.when(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()))
                    .thenReturn(FIRST_ID, USED_ID, SECOND_ID, THIRD_ID);

            cancelExpiredInvoicesUseCase.process();

            generator.verify(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()), times(4));
        }

        assertThat(List.of(assertCancellation(first), assertCancellation(second)))
                .extracting(invoice -> invoice.getCorrection().getBusinessId())
                .containsExactlyInAnyOrder(SECOND_ID, THIRD_ID);
        assertThat(deferredMessageRepository.findAll()).extracting(DeferredMessage::getTopic)
                .containsExactlyInAnyOrder(
                        PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC,
                        PreziusInvoiceExpiredEvent.TypeRef.DEFAULT_TOPIC,
                        PajarCreateSalesOrderCommand.TypeRef.DEFAULT_TOPIC,
                        PreziusInvoiceExpiredEvent.TypeRef.DEFAULT_TOPIC);
    }

    @ParameterizedTest
    @EnumSource(CancellationEntryPoint.class)
    void givenRepeatedCorrectionBusinessIdCollisions_whenCanceling_thenRollbackAfterThreeAttempts(final CancellationEntryPoint entryPoint) {
        storeUsedCorrectionBusinessId();
        final Invoice invoice = storeInvoice("SAP-EXHAUSTED", LocalDate.now().minusDays(1), entryPoint.billableKind());

        try (final var generator = mockStatic(BusinessIdGenerator.class)) {
            generator.when(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any())).thenReturn(USED_ID);

            assertThatThrownBy(() -> cancel(entryPoint, invoice)).isInstanceOf(CorrectionBusinessIdCollisionException.class);

            generator.verify(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()), times(3));
        }

        assertNoCancellation(invoice);
        assertThat(deferredMessageRepository.findAll()).isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM idempotent_processing", Integer.class)).isZero();
    }

    @ParameterizedTest
    @EnumSource(CancellationEntryPoint.class)
    void givenUnrelatedIntegrityViolation_whenCanceling_thenRollbackWithoutRetry(final CancellationEntryPoint entryPoint) {
        final Invoice invoice = storeInvoice("SAP-INVALID", LocalDate.now().minusDays(1), entryPoint.billableKind());

        try (final var generator = mockStatic(BusinessIdGenerator.class)) {
            generator.when(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()))
                    .thenReturn("X".repeat(22));

            assertThatThrownBy(() -> cancel(entryPoint, invoice)).isExactlyInstanceOf(DataIntegrityViolationException.class);

            generator.verify(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()), times(1));
        }

        assertNoCancellation(invoice);
        assertThat(deferredMessageRepository.findAll()).isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM idempotent_processing", Integer.class)).isZero();
    }

    @Test
    void givenRepeatedCollisionsLaterInExpiryBatch_whenProcessing_thenRollbackEarlierCancellationsAndMessages() {
        storeUsedCorrectionBusinessId();
        final Invoice first = storeInvoice("SAP-FIRST", LocalDate.now().minusDays(1));
        final Invoice second = storeInvoice("SAP-SECOND", LocalDate.now().minusDays(1));

        try (final var generator = mockStatic(BusinessIdGenerator.class)) {
            generator.when(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()))
                    .thenReturn(FIRST_ID, USED_ID, SECOND_ID, USED_ID, THIRD_ID, USED_ID);

            assertThatThrownBy(cancelExpiredInvoicesUseCase::process).isInstanceOf(CorrectionBusinessIdCollisionException.class);

            generator.verify(() -> BusinessIdGenerator.generateCorrectionBusinessId(anyString(), any()), times(6));
        }

        assertNoCancellation(first);
        assertNoCancellation(second);
        assertThat(deferredMessageRepository.findAll()).isEmpty();
    }

    private Invoice storeInvoice(final String sapSalesOrderId, final LocalDate paymentDueOn) {
        return storeInvoice(sapSalesOrderId, paymentDueOn, BillableKind.APPLICATION);
    }

    private Invoice storeInvoice(final String sapSalesOrderId, final LocalDate paymentDueOn, final BillableKind billableKind) {
        return storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(billableKind)
                .office(ControlOffice.BAZG)
                .sapSalesOrderId(sapSalesOrderId)
                .creationDate(paymentDueOn.minusDays(30).atStartOfDay())
                .paymentDueOn(paymentDueOn)
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));
    }

    private void storeUsedCorrectionBusinessId() {
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .correction(InvoiceCorrection.builder()
                        .businessId(USED_ID)
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .salesOrderRequestId(UUID.randomUUID())
                        .build())));
    }

    private Invoice assertCancellation(final Invoice invoice) {
        final Invoice updated = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(updated.getCanceledAt()).isNotNull();
        assertThat(updated.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
        assertThat(updated.getCorrection().getReferencedSapSalesOrderId()).isEqualTo(invoice.getSapSalesOrderId());
        assertThat(updated.getCorrection().getPositionCorrectionSnapshot().updatedPositions())
                .usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(invoice.getInvoiceItems().getFirst().getBilling().toCancellationPositions());
        assertThat(updated.getCorrection().getSalesOrderRequestId()).isNotNull();
        assertThat(jdbcTemplate.queryForMap("""
                SELECT correction_sales_order_id, correction_sales_order_request_id FROM invoice WHERE id = ?
                """, invoice.getId()).values()).containsOnly(updated.getCorrection().getSalesOrderRequestId());
        return updated;
    }

    private void assertNoCancellation(final Invoice invoice) {
        assertThat(invoiceRepository.findById(invoice.getId()).orElseThrow())
                .usingRecursiveComparison().ignoringFields("invoiceItems").isEqualTo(invoice);
    }

    private void cancel(final CancellationEntryPoint entryPoint, final Invoice invoice) {
        switch (entryPoint) {
            case INVOICE -> cancelSingleInvoiceUseCase.processByInvoiceId(
                    invoice.getId(), "Collision recovery", AuthorizationInfo.createCanAccessAll());
            case EXPIRED_BATCH -> cancelExpiredInvoicesUseCase.process();
            case KAFKA_MESSAGE -> processApplicationCanceled(
                    new ApplicationCanceledEventBuilder(invoice.getInvoiceItems().getFirst().getBillableId()).build());
        }
    }

    private void processApplicationCanceled(final PreziusApplicationCanceledEvent event) {
        final Object adapter = applicationContext.getBean("preziusApplicationCanceledEventAdapter");
        final var process = ReflectionUtils.findMethod(adapter.getClass(), "process", PreziusApplicationCanceledEvent.class);
        assertThat(process).isNotNull();
        ReflectionUtils.makeAccessible(process);
        ReflectionUtils.invokeMethod(process, adapter, event);
    }

    private enum CancellationEntryPoint {
        INVOICE, EXPIRED_BATCH, KAFKA_MESSAGE;

        BillableKind billableKind() {
            return this == INVOICE ? BillableKind.MANUAL : BillableKind.APPLICATION;
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class OutboxTestConfiguration {
        @Bean
        TransactionalOutbox transactionalOutbox(final DeferredMessageRepository deferredMessageRepository,
                                               final FailedMessageRepository failedMessageRepository) {
            final MessageSerializer serializer = mock();
            when(serializer.serializeMessage(any(), anyString())).thenAnswer(invocation -> invocation.getArgument(0).toString().getBytes(UTF_8));
            return new TransactionalOutbox(null, serializer, deferredMessageRepository, failedMessageRepository,
                    mock(AfterCommitMessageSender.class), mock(ContractsValidator.class), Optional.empty(),
                    mock(OutboxTracing.class), List.of());
        }
    }

    private static final class ApplicationCanceledEventBuilder
            extends AvroDomainEventBuilder<ApplicationCanceledEventBuilder, PreziusApplicationCanceledEvent> {

        private ApplicationCanceledEventBuilder(final UUID applicationId) {
            super(PreziusApplicationCanceledEvent::new);
            idempotenceId(UUID.randomUUID().toString());
            setReferences(ApplicationCanceledReferences.newBuilder()
                    .setApplicationReference(ApplicationReference.newBuilder()
                            .setType("application")
                            .setApplicationId(applicationId.toString())
                            .setApplicationBusinessId("APPLICATION-1")
                            .setAccepted(true)
                            .build())
                    .build());
        }

        @Override
        protected ApplicationCanceledEventBuilder self() {
            return this;
        }

        @Override
        protected String getServiceName() {
            return "prezius-application-scs";
        }

        @Override
        protected String getSystemName() {
            return "prezius";
        }
    }
}
