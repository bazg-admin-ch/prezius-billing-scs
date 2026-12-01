package ch.admin.bazg.prezius.billing.adapter.in.rest.test.events;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelExpiredInvoicesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "BillingEvents")
@RestController
@RequestMapping("/test-api/events")
@Profile("!prod")
@RequiredArgsConstructor
class TriggerExpiredInvoiceCancellationTestRestController {

    private final CancelExpiredInvoicesUseCase cancelExpiredInvoicesUseCase;

    @Operation(
            summary = "Trigger cancellation of expired invoices",
            description = """
                    Triggers the batch job that finds all invoices whose paymentDuePeriod
                    has been exceeded and cancels them according to the invoice policy.
                    """
    )
    @PostMapping("/trigger-expired-invoice-cancellation")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasRoleForAllPartners('errorhandling', 'retry')")
    public void triggerExpiredInvoiceCancellation() {
        cancelExpiredInvoicesUseCase.process();
    }
}

