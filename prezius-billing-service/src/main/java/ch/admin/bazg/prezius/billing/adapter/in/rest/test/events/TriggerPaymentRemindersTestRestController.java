package ch.admin.bazg.prezius.billing.adapter.in.rest.test.events;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SendPaymentRemindersUseCase;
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
class TriggerPaymentRemindersTestRestController {

    private final SendPaymentRemindersUseCase sendPaymentRemindersUseCase;

    @Operation(
            summary = "Trigger sending payment reminders for unpaid invoices",
            description = """
                    Triggers the batch job that finds all unpaid invoices for which the
                    paymentReminderLeadPeriod has been reached and no reminder was sent yet,
                    and sends payment reminders to the corresponding business partners.
                    """
    )
    @PostMapping("/trigger-payment-reminders")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasRoleForAllPartners('errorhandling', 'retry')")
    public void triggerPaymentReminders() {
        sendPaymentRemindersUseCase.process();
    }
}

