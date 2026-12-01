package ch.admin.bazg.prezius.billing.adapter.in.scheduler;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelExpiredInvoicesUseCase;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Profile("!mock-job-schedulers")
@Component
@RequiredArgsConstructor
class CancelExpiredInvoicesScheduler {
    private final CancelExpiredInvoicesUseCase cancelExpiredInvoicesUseCase;

    @Scheduled(cron = "${cancel-expired-invoices-scheduler.cron-expression}")
    @SchedulerLock(name = "CancelExpiredInvoicesScheduler", lockAtMostFor = "PT30M")
    public void cancelExpiredInvoices() {
        cancelExpiredInvoicesUseCase.process();
    }
}
