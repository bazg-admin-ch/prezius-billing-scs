package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Random;
import java.util.UUID;
import java.util.function.Function;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class InvoiceItemGenerator {

    public static InvoiceItem generateForHallmarking() {
        return generateForHallmarking(null);
    }

    public static InvoiceItem generateForHallmarking(final Function<InvoiceItem.InvoiceItemBuilder, InvoiceItem.InvoiceItemBuilder> invoiceItemDecorator) {
        final var billing = BillingGenerator.generateForHallmarking();
        final int randomInt = new Random().nextInt(1000);
        final String orderBusinessId = "ORDER_" + randomInt;
        final var invoiceItem = InvoiceItem.createNew(
                orderBusinessId, UUID.randomUUID(), billing, ControlOffice.BASC,
                "100100", null
        );
        if (invoiceItemDecorator != null) {
            return invoiceItemDecorator.apply(invoiceItem.toBuilder()).build();
        }
        return invoiceItem;
    }

    public static InvoiceItem generateForAnalysis() {
        return generateForAnalysis(null);
    }

    public static InvoiceItem generateForAnalysis(final Function<InvoiceItem.InvoiceItemBuilder, InvoiceItem.InvoiceItemBuilder> invoiceItemDecorator) {
        final var billing = BillingGenerator.generateForAnalysis();
        final int randomInt = new Random().nextInt(1000);
        final String orderBusinessId = "ORDER_" + randomInt;
        final var invoiceItem = InvoiceItem.createNew(
                orderBusinessId, UUID.randomUUID(), billing, ControlOffice.BASC,
                "100100", null
        );
        if (invoiceItemDecorator != null) {
            return invoiceItemDecorator.apply(invoiceItem.toBuilder()).build();
        }
        return invoiceItem;
    }

    public static InvoiceItem generateForManual() {
        return generateForManual(null);
    }

    public static InvoiceItem generateForManual(final Function<InvoiceItem.InvoiceItemBuilder, InvoiceItem.InvoiceItemBuilder> invoiceItemDecorator) {
        final var billing = BillingGenerator.generateForManual();
        final int randomInt = new Random().nextInt(1000);
        final String billableBusinessId = "MANUAL_" + randomInt;
        final var invoiceItem = InvoiceItem.createNew(
                billableBusinessId, UUID.randomUUID(), billing, ControlOffice.BAZG,
                "100100", null
        );
        if (invoiceItemDecorator != null) {
            return invoiceItemDecorator.apply(invoiceItem.toBuilder()).build();
        }
        return invoiceItem;
    }

    public static InvoiceItem generateForApplication() {
        return generateForApplication(null);
    }

    public static InvoiceItem generateForApplication(final Function<InvoiceItem.InvoiceItemBuilder, InvoiceItem.InvoiceItemBuilder> invoiceItemDecorator) {
        final var billing = BillingGenerator.generateForApplication();
        final int randomInt = new Random().nextInt(1000);
        final String billableBusinessId = "APPLICATION_" + randomInt;
        final var invoiceItem = InvoiceItem.createNew(
                billableBusinessId, UUID.randomUUID(), billing, ControlOffice.BAZG,
                "100100", null
                                                     );
        if (invoiceItemDecorator != null) {
            return invoiceItemDecorator.apply(invoiceItem.toBuilder()).build();
        }
        return invoiceItem;
    }

    public static InvoiceItem generateForRegistration() {
        return generateForRegistration(null);
    }

    public static InvoiceItem generateForRegistration(final Function<InvoiceItem.InvoiceItemBuilder, InvoiceItem.InvoiceItemBuilder> invoiceItemDecorator) {
        final var billing = BillingGenerator.generateForRegistration();
        final int randomInt = new Random().nextInt(1000);
        final String billableBusinessId = "REGISTRATION_" + randomInt;
        final var invoiceItem = InvoiceItem.createNew(
                billableBusinessId, UUID.randomUUID(), billing, ControlOffice.BAZG,
                "100100", null
        );
        if (invoiceItemDecorator != null) {
            return invoiceItemDecorator.apply(invoiceItem.toBuilder()).build();
        }
        return invoiceItem;
    }
}
