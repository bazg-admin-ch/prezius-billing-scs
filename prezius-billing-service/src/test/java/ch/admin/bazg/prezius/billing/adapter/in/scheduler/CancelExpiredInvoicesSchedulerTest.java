package ch.admin.bazg.prezius.billing.adapter.in.scheduler;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelExpiredInvoicesUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CancelExpiredInvoicesSchedulerTest {

    @Mock
    private CancelExpiredInvoicesUseCase cancelExpiredInvoicesUseCase;
    @InjectMocks
    private CancelExpiredInvoicesScheduler schedulerUnderTest;

    @Test
    void whenSchedulerIsExecuted_thenCallUseCase() {
        schedulerUnderTest.cancelExpiredInvoices();

        verify(cancelExpiredInvoicesUseCase).process();
    }
}

