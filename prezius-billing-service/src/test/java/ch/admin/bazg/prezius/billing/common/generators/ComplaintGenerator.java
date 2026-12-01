package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.valueobjects.Complaint;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Function;

@Component
public class ComplaintGenerator {

    public Complaint generate() {
        return this.generate(null);
    }

    public Complaint generate(final Function<Complaint.ComplaintBuilder, Complaint.ComplaintBuilder> decorator) {
        final var complaint = new Complaint(
                UUID.randomUUID(), null,
                1, 2,
                BigDecimal.TWO);
        if (decorator != null) {
            return decorator.apply(complaint.toBuilder()).build();
        }
        return complaint;
    }
}
