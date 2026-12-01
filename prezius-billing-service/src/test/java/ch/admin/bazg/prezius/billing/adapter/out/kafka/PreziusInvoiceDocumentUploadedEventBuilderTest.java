package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PreziusInvoiceDocumentUploadedEventBuilderTest {

    private static final UUID BILLABLE_ID = UUID.randomUUID();
    private static final String DOCUMENT_LINK = "https://storage.example.com/documents/invoice-2024-001.pdf";

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenAllFieldsProvided_thenBuildEvent() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.APPLICATION)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication(item -> item.billableId(BILLABLE_ID)))));
        final var event = PreziusInvoiceDocumentUploadedEventBuilder.create()
                                                                    .invoice(invoice)
                                                                    .documentLink(DOCUMENT_LINK)
                                                                    .idempotenceId(invoice.getId().toString())
                                                                    .build();

        // Assert
        assertThat(event.getReferences().getBillableReferences()).hasSize(1);
        assertThat(event.getReferences().getBillableReferences().getFirst().getBillableId())
                .isEqualTo(BILLABLE_ID.toString());
        assertThat(event.getReferences().getBillableReferences().getFirst().getBillableKind())
                .isEqualTo(BillableKind.APPLICATION);
        assertThat(event.getReferences().getDocumentReference().getLink())
                .isEqualTo(DOCUMENT_LINK);
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(invoice.getId().toString());
    }

    @Test
    void whenBillableKindIsOrder_thenBuildEvent() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.ORDER)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForHallmarking(item -> item.billableId(BILLABLE_ID)))));
        final var event = PreziusInvoiceDocumentUploadedEventBuilder.create()
                                                                    .invoice(invoice)
                                                                    .documentLink(DOCUMENT_LINK)
                                                                    .idempotenceId(invoice.getId().toString())
                                                                    .build();

        // Assert
        assertThat(event.getReferences().getBillableReferences().getFirst().getBillableKind())
                .isEqualTo(BillableKind.ORDER);
    }

    @ParameterizedTest
    @EnumSource(ch.admin.bazg.prezius.billing.domain.BillableKind.class)
    void whenBillableKindIsSupported_thenBuildEvent(
            final ch.admin.bazg.prezius.billing.domain.BillableKind billableKind) {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .billableKind(billableKind)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication(item -> item.billableId(BILLABLE_ID)))));

        final var event = PreziusInvoiceDocumentUploadedEventBuilder.create()
                .invoice(invoice)
                .documentLink(DOCUMENT_LINK)
                .idempotenceId(invoice.getId().toString())
                .build();

        assertThat(event.getReferences().getBillableReferences().getFirst().getBillableKind())
                .isEqualTo(BillableKind.valueOf(billableKind.name()));
    }

    @Test
    void whenBillableKindIsNull_thenThrowException() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .billableKind(null)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication(item -> item.billableId(BILLABLE_ID)))));
        final var builder = PreziusInvoiceDocumentUploadedEventBuilder.create()
                                                                    .invoice(invoice)
                                                                    .documentLink(DOCUMENT_LINK)
                                                                    .idempotenceId(invoice.getId().toString());

        // Act & Assert
        assertThrows(AvroMessageBuilderException.class, builder::build);
    }

    @Test
    void whenDocumentLinkIsNull_thenThrowException() {
        final var invoice = InvoiceGenerator.generate(
                i -> i
                        .id(UUID.randomUUID())
                        .billableKind(ch.admin.bazg.prezius.billing.domain.BillableKind.APPLICATION)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication(item -> item.billableId(BILLABLE_ID)))));
        final var builder = PreziusInvoiceDocumentUploadedEventBuilder.create()
                                                                    .invoice(invoice)
                                                                    .documentLink(null)
                                                                    .idempotenceId(invoice.getId().toString());

        // Act & Assert
        assertThrows(AvroMessageBuilderException.class, builder::build);
    }
}