package ch.admin.bazg.prezius.billing.adapter.in.scheduler;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateMonthlyInvoicesUseCase;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Profile("!mock-job-schedulers")
@Component
@RequiredArgsConstructor
class CreateMonthlyInvoicesScheduler {

    private final CreateMonthlyInvoicesUseCase createMonthlyInvoicesUseCase;

    @Scheduled(cron = "${scheduler.cron-expression}")
    @SchedulerLock(name = "CreateMonthlyInvoicesScheduler", lockAtMostFor = "PT1H")
    public void makeMonthlyInvoicing() {
        createMonthlyInvoicesUseCase.processAll();
    }
}
