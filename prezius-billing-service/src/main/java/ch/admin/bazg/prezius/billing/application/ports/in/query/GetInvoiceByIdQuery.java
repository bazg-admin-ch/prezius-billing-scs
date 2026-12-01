package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Validated
public interface GetInvoiceByIdQuery {

    Output getById(@NotNull UUID id);

    @Builder
    record Output(UUID id,
                  String businessId,
                  String businessPartner,
                  String intermediaryBusinessPartner,
                  String businessPartnerId,
                  String intermediaryBusinessPartnerId,
                  ControlOffice office,
                  LocalDate creationDate,
                  List<InvoiceItem> items
    ) {
        @Builder
        public record InvoiceItem(
                String id,
                String billableBusinessId
        ) {
        }
    }
}