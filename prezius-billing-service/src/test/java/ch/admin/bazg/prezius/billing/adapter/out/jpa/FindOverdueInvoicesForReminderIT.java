package ch.admin.bazg.prezius.billing.adapter.out.jpa;
import ch.admin.bazg.prezius.billing.common.ITPersistenceBase;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class FindOverdueInvoicesForReminderIT extends ITPersistenceBase {

    private final InvoiceJpaAdapter adapterUnderTest;

    @Test
    void findOverdueInvoicesForReminder_whenNoInvoices_thenReturnEmpty() {
        final List<Invoice> result = adapterUnderTest.findOverdueInvoicesWithoutReminderSent(LocalDate.now());
        assertThat(result).isEmpty();
    }
    @Test
    void findOverdueInvoicesForReminder_whenInvoiceIsDueAndUnpaidWithNoReminderSent_thenReturnIt() {
        final LocalDate dueDate = LocalDate.now().minusDays(5);
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(dueDate)
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(true)
                )
        );
        final List<Invoice> result = adapterUnderTest.findOverdueInvoicesWithoutReminderSent(LocalDate.now());
        assertThat(result)
                .hasSize(1)
                .extracting(Invoice::getId)
                .containsExactly(invoice.getId());
    }
    @Test
    void findOverdueInvoicesForReminder_whenReminderIsDisabled_thenDoNotReturnIt() {
        final LocalDate dueDate = LocalDate.now().minusDays(5);
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(dueDate)
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(false)
                )
        );
        final List<Invoice> result = adapterUnderTest.findOverdueInvoicesWithoutReminderSent(LocalDate.now());
        assertThat(result).isEmpty();
    }
    @Test
    void findOverdueInvoicesForReminder_whenInvoiceIsPaid_thenDoNotReturnIt() {
        final LocalDate dueDate = LocalDate.now().minusDays(5);
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(dueDate)
                        .paidAt(LocalDateTime.now())
                        .paymentReminderSentAt(null)
                )
        );
        final List<Invoice> result = adapterUnderTest.findOverdueInvoicesWithoutReminderSent(LocalDate.now());
        assertThat(result).isEmpty();
    }
    @Test
    void findOverdueInvoicesForReminder_whenReminderAlreadySent_thenDoNotReturnIt() {
        final LocalDate dueDate = LocalDate.now().minusDays(5);
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(dueDate)
                        .paidAt(null)
                        .paymentReminderSentAt(LocalDateTime.now().minusDays(3))
                )
        );
        final List<Invoice> result = adapterUnderTest.findOverdueInvoicesWithoutReminderSent(LocalDate.now());
        assertThat(result).isEmpty();
    }
    @Test
    void findOverdueInvoicesForReminder_whenMultipleInvoicesMatchCriteria_thenReturnAll() {
        final Invoice invoice1 = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(5))
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(true)
                )
        );
        final Invoice invoice2 = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(10))
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(true)
                                         )
        );
        final List<Invoice> result = adapterUnderTest.findOverdueInvoicesWithoutReminderSent(LocalDate.now());
        assertThat(result)
                .hasSize(2)
                .extracting(Invoice::getId)
                .containsExactlyInAnyOrder(invoice1.getId(), invoice2.getId());
    }
}
