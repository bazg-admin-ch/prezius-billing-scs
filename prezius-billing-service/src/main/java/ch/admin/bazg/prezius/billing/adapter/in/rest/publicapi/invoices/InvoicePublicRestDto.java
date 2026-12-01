package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.invoices;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;

import java.util.UUID;

record InvoicePublicRestDto(UUID id,
                            String businessId,
                            String businessPartnerId,
                            String intermediaryBusinessPartnerId,
                            ControlOffice office
) {
}
