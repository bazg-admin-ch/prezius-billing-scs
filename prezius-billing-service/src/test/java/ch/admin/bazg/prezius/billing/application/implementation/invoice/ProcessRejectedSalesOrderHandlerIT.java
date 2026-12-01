package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.ProcessRejectedSalesOrderUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ProcessRejectedSalesOrderHandlerIT extends ITBase {

    private final ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);

    private final ProcessRejectedSalesOrderHandler handlerUnderTest;

    @BeforeEach
    void initLogCapture() {
        logger.addAppender(listAppender);
        listAppender.start();
    }

    @AfterEach
    void tearDownLogCapture() {
        listAppender.stop();
        listAppender.list.clear();
        logger.detachAppender(listAppender);
    }

    @Test
    void whenInvoiceForSalesRequestIdIsPresent_thenLogErrorAndWarning() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.status(InvoiceStatus.REQUESTED)));
        final var item = new ProcessRejectedSalesOrderUseCase.Input.Item("id", "msg");
        final var input = new ProcessRejectedSalesOrderUseCase.Input(invoice.getId(), List.of(item));

        handlerUnderTest.process(input);
        assertThat(listAppender.list).hasSize(2);
        assertThat(listAppender.list.getFirst().getLevel()).isEqualTo(Level.ERROR);
        assertThat(listAppender.list.getLast().getLevel()).isEqualTo(Level.WARN);
    }

    @Test
    void whenInvoiceInRequestedStatusForSalesRequestIdIsPresent_thenUpdateStatusToRejected() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.status(InvoiceStatus.REQUESTED)));
        final var input = new ProcessRejectedSalesOrderUseCase.Input(invoice.getId(), List.of());

        handlerUnderTest.process(input);

        final Invoice updatedInvoice = this.invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.REJECTED);
        assertThat(updatedInvoice.getCorrection()).isNull();
    }

    @Test
    void whenCorrectionInvoiceForSalesRequestIdIsPresent_thenUpdateStatusToRejectedAndLogErrorAndWarning() {
        final UUID correctionRequestId = UUID.randomUUID();
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(correctionRequestId)
                        .businessId("260330-PMIC-00-123456")
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build())
                .correctionSalesOrderId(correctionRequestId)));
        final var item = new ProcessRejectedSalesOrderUseCase.Input.Item("id", "msg");
        final var input = new ProcessRejectedSalesOrderUseCase.Input(correctionRequestId, List.of(item));

        handlerUnderTest.process(input);
        assertThat(listAppender.list).hasSize(2);
        assertThat(listAppender.list.getFirst().getLevel()).isEqualTo(Level.ERROR);
        assertThat(listAppender.list.getLast().getLevel()).isEqualTo(Level.WARN);

        final Invoice updatedInvoice = this.invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getCorrection()).isNotNull();
        assertThat(updatedInvoice.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REJECTED);
    }

    @Test
    void whenNoItemsArePresent_thenLogOneError() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.status(InvoiceStatus.REQUESTED)));
        final var input = new ProcessRejectedSalesOrderUseCase.Input(invoice.getId(), List.of());

        handlerUnderTest.process(input);
        assertThat(listAppender.list).hasSize(1);
        assertThat(listAppender.list.getFirst().getLevel()).isEqualTo(Level.ERROR);
    }

    @Test
    void whenInvoiceIsNotPresent_thenThrow() {
        final var item = new ProcessRejectedSalesOrderUseCase.Input.Item("id", "msg");
        final var input = new ProcessRejectedSalesOrderUseCase.Input(UUID.randomUUID(), List.of(item));

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(InvoiceBySalesOrderIdNotFoundException.class)
                .hasMessageContaining(input.salesOrderRequestId().toString());
    }
}
