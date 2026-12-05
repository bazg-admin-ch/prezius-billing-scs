package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublishSalesOrderCommandServiceTest {

    @Mock
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Mock
    private GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;

    @InjectMocks
    private PublishSalesOrderCommandService publishSalesOrderCommandService;

    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void whenExternalRecipientOnNeOffice_thenPublishInvoiceCreatedEventWithoutSalesOrderCommandAndWithoutBusinessPartnerLookup() {
        final Invoice invoice = Invoice.createNewForManual(externalRecipient(), List.of(), ControlOffice.CDFC);

        publishSalesOrderCommandService.publishInvoiceCreation(invoice);

        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoice);
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
        verifyNoInteractions(getBusinessPartnersLocalPort);
    }

    @Test
    void whenExternalRecipientOnBazgOffice_thenPublishSalesOrderCommandWithExternalRecipientAndNoIntermediary() {
        final Invoice invoice = Invoice.createNewForManual(externalRecipient(), List.of(), ControlOffice.BIEC);

        publishSalesOrderCommandService.publishInvoiceCreation(invoice);

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                eq(invoice), eq(invoice.getExternalRecipient()), isNull(), eq(false), eq(false));
        verifyNoInteractions(getBusinessPartnersLocalPort);
    }

    @Test
    void whenBusinessPartnerRecipientOnBazgOffice_thenLookupBusinessPartnerAndPublishSalesOrderCommand() {
        final BusinessPartner businessPartner = businessPartnerGenerator.generate(bp -> bp.id("bp-1"));
        when(getBusinessPartnersLocalPort.getById("bp-1")).thenReturn(Optional.of(businessPartner));
        final Invoice invoice = Invoice.createNewForManual("bp-1", List.of(), ControlOffice.BIEC);

        publishSalesOrderCommandService.publishInvoiceCreation(invoice);

        verify(publishTransactionalEventsPort).publishInvoiceCreatedEvent(invoice);
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                eq(invoice), eq(businessPartner), isNull(), eq(false), eq(false));
    }

    @Test
    void whenBusinessPartnerRecipientNotFound_thenThrowBusinessPartnerNotFoundExceptionAndPublishNothing() {
        when(getBusinessPartnersLocalPort.getById("unknown")).thenReturn(Optional.empty());
        final Invoice invoice = Invoice.createNewForManual("unknown", List.of(), ControlOffice.BIEC);

        assertThrows(BusinessPartnerNotFoundException.class, () -> publishSalesOrderCommandService.publishInvoiceCreation(invoice));
        verifyNoInteractions(publishTransactionalEventsPort);
    }

    @ParameterizedTest
    @MethodSource("correctionAndRetryPublications")
    void givenExternalRecipient_whenPublishingCorrectionOrRetry_thenUseStoredRecipientWithoutLookup(final Publication publication) {
        final Invoice invoice = Invoice.createNewForManual(externalRecipient(), List.of(), ControlOffice.BIEC);

        publication.publish().accept(publishSalesOrderCommandService, invoice);

        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(
                eq(invoice), eq(invoice.getExternalRecipient()), isNull(), eq(publication.retry()), eq(publication.correction()));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
        verifyNoInteractions(getBusinessPartnersLocalPort);
    }

    private static Stream<Publication> correctionAndRetryPublications() {
        return Stream.of(
                new Publication(PublishSalesOrderCommandService::publishCorrection, false, true),
                new Publication(PublishSalesOrderCommandService::publishCorrectionRetry, true, true),
                new Publication(PublishSalesOrderCommandService::publishRetry, true, false));
    }

    private record Publication(BiConsumer<PublishSalesOrderCommandService, Invoice> publish, boolean retry, boolean correction) {}

    private static ExternalInvoiceRecipient externalRecipient() {
        return ExternalInvoiceRecipient.builder()
                .name("Max Muster")
                .addressStreet("Bahnhofstrasse")
                .addressNumber("12a")
                .addressCity("Bern")
                .addressZipCode("3003")
                .addressCountry("CH")
                .correspondenceLanguage("de")
                .build();
    }
}
