package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

@Component
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class InvoiceGenerator {

    public static Invoice generate() {
        return generate(null);
    }

    public static Invoice generate(final Function<Invoice.InvoiceBuilder, Invoice.InvoiceBuilder> decorator) {
        final var invoice = Invoice.createNewForOrder(
                true, "1000345", null,
                ControlOffice.BASC, List.of(InvoiceItemGenerator.generateForHallmarking()));
        if (decorator != null) {
            return decorator.apply(invoice.toBuilder()).build();
        }
        return invoice;
    }
}
