package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class PublishSalesOrderCommandServiceIT extends ITBase {

    private final PublishSalesOrderCommandService serviceUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void givenManualInvoice_whenPublishingInvoiceCreation_thenPublishInvoiceCreatedEventAndSalesOrderCommand() {
        final var storedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("4654324")));
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId(storedBusinessPartner.getId())
                .billableKind(BillableKind.MANUAL)
                .office(ControlOffice.BASC));

        serviceUnderTest.publishInvoiceCreation(invoice);

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                eq(invoice),
                any(BusinessPartner.class),
                eq(null),
                eq(false),
                eq(false));
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoice);
    }

    @Test
    void whenBusinessPartnerExistsAndOfficeIsBazg_thenPublishCommand() {
        final var storedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("4654324")));
        final var invoice = InvoiceGenerator.generate(i -> i
                        .id(UUID.randomUUID())
                        .businessPartnerId(storedBusinessPartner.getId())
                        .intermediaryBusinessPartnerId(null)
                        .office(ControlOffice.BASC));

        serviceUnderTest.publishRetry(invoice);

        final var bpArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final var intermediaryArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(eq(invoice), bpArgumentCaptor.capture(), intermediaryArgumentCaptor.capture(), eq(true), eq(false));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
        assertThat(bpArgumentCaptor.getValue().getId()).isEqualTo(storedBusinessPartner.getId());
        assertThat(intermediaryArgumentCaptor.getValue()).isNull();
    }

    @Test
    void whenCorrectionRetryAndOfficeIsBazg_thenPublishCorrectionCommandWithoutInvoiceCreatedEvent() {
        final var storedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("4654324")));
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId(storedBusinessPartner.getId())
                .office(ControlOffice.BASC));

        serviceUnderTest.publishCorrectionRetry(invoice);

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(eq(invoice), any(BusinessPartner.class), eq(null), eq(true), eq(true));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void whenCorrectionAndOfficeIsBazg_thenPublishCorrectionCommandWithoutInvoiceCreatedEvent() {
        final var storedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("4654324")));
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId(storedBusinessPartner.getId())
                .office(ControlOffice.BASC));

        serviceUnderTest.publishCorrection(invoice);

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(eq(invoice), any(BusinessPartner.class), eq(null), eq(false), eq(true));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void whenIntermediaryBusinessPartnerIsSetAndExistsAndOfficeIsBazg_thenPublishCommandWithIntermediaryBp() {
        final var storedBusinessPartner = storageHelper.store(
                businessPartnerGenerator.generate(bp -> bp.id("80685")));
        final var storedIntermediaryBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("1239875")));
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId(storedBusinessPartner.getId())
                .intermediaryBusinessPartnerId(storedIntermediaryBusinessPartner.getId())
                .office(ControlOffice.BASC));

        serviceUnderTest.publishInvoiceCreation(invoice, false);

        final var bpArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        final var intermediaryArgumentCaptor = ArgumentCaptor.forClass(BusinessPartner.class);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(eq(invoice), bpArgumentCaptor.capture(), intermediaryArgumentCaptor.capture(), eq(false), eq(false));
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoice);
        assertThat(bpArgumentCaptor.getValue().getId()).isEqualTo(storedBusinessPartner.getId());
        assertThat(intermediaryArgumentCaptor.getValue().getId()).isEqualTo(storedIntermediaryBusinessPartner.getId());
    }

    @Test
    void whenBusinessPartnerExistsAndOfficeIsNe_thenPublishOnlyInvoiceCreatedEvent() {
        final var storedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate());
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId(storedBusinessPartner.getId())
                .office(ControlOffice.CDFC));

        serviceUnderTest.publishInvoiceCreation(invoice, false);

        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoice);
    }

    @Test
    void whenBusinessPartnerDoesNotExists_thenDoThrowException() {
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId("does not exist")
                .office(ControlOffice.BASC));

        assertThrows(BusinessPartnerNotFoundException.class, () -> serviceUnderTest.publishInvoiceCreation(invoice, false));
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void whenIntermediaryBusinessPartnerDoesNotExists_thenDoThrowException() {
        final var storedBusinessPartner = storageHelper.store(businessPartnerGenerator.generate());
        final var invoice = InvoiceGenerator.generate(i -> i
                .id(UUID.randomUUID())
                .businessPartnerId(storedBusinessPartner.getId())
                .intermediaryBusinessPartnerId("does not exist")
                .office(ControlOffice.BASC));

        assertThrows(BusinessPartnerNotFoundException.class, () -> serviceUnderTest.publishInvoiceCreation(invoice, false));
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

}