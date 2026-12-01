package ch.admin.bazg.prezius.billing.adapter.in.scheduler;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SendPaymentRemindersUseCase;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Profile("!mock-job-schedulers")
@Component
@RequiredArgsConstructor
class SendPaymentRemindersScheduler {

    private final SendPaymentRemindersUseCase sendPaymentRemindersUseCase;

    @Scheduled(cron = "${payment-reminder-scheduler.cron-expression}")
    @SchedulerLock(name = "SendPaymentRemindersScheduler", lockAtMostFor = "PT30M")
    public void sendPaymentReminders() {
        sendPaymentRemindersUseCase.process();
    }
}
