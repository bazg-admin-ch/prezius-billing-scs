package ch.admin.bazg.prezius.billing.adapter.in.rest.devops;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateMonthlyInvoicesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@Tag(name = "Error Handling API")
@RestController
@RequestMapping("/api/devops")
@RequiredArgsConstructor
class CreateMonthlyInvoicesDevopsRestController {

    @Value("${scheduler.cron-expression}")
    private String billingSchedulerCronExpressionString;

    private final CreateMonthlyInvoicesUseCase createMonthlyInvoicesUseCase;

    @Operation(summary = """
            Creates invoices for invoice items without existing invoice which were created either
            before the given point in time or before the end of the last invoice period
            """)
    @PostMapping(value = "/invoices")
    @PreAuthorize("hasRole('errorhandling', 'retry')")
    public void create(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            final LocalDateTime cutoffDate) {
        final CronExpression cronExpression = CronExpression.parse(this.billingSchedulerCronExpressionString);
        final LocalDateTime finalCutoffDate = cutoffDate != null ? cutoffDate : cronExpression.next(LocalDateTime.now().minusMonths(1));

        createMonthlyInvoicesUseCase.processUntilCutoffDate(finalCutoffDate);
    }
}
