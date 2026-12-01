package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceJpaAdapterTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @InjectMocks
    private InvoiceJpaAdapter adapterUnderTest;

    @Test
    void storeCorrection_whenConstraintViolationHasNullConstraintName_thenPropagateException() {
        final Invoice invoice = InvoiceGenerator.generate(i -> i.invoiceItems(List.of()));
        final var cause = new ConstraintViolationException("constraint", new SQLException(), null);
        when(invoiceRepository.saveAndFlush(invoice)).thenThrow(new DataIntegrityViolationException("error", cause));

        assertThatThrownBy(() -> adapterUnderTest.storeCorrection(invoice))
                .isExactlyInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void storeCorrection_whenConstraintViolationHasOtherConstraintName_thenPropagateException() {
        final Invoice invoice = InvoiceGenerator.generate(i -> i.invoiceItems(List.of()));
        final var cause = new ConstraintViolationException("constraint", new SQLException(), "uk_other_constraint");
        when(invoiceRepository.saveAndFlush(invoice)).thenThrow(new DataIntegrityViolationException("error", cause));

        assertThatThrownBy(() -> adapterUnderTest.storeCorrection(invoice))
                .isExactlyInstanceOf(DataIntegrityViolationException.class);
    }
}
