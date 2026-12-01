package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetInvoiceByIdHandlerIT extends ITBase {

    private final GetInvoiceByIdHandler handlerUnderTest;
    private final BusinessPartnerGenerator businessPartnerGenerator;

    @Test
    void whenGetById_thenReturnInvoiceWithRegisteredBusinessPartner() {
        final Invoice invoice = storageHelper.store(InvoiceGenerator.generate());
        final BusinessPartner businessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(invoice.getBusinessPartnerId())));

        final var actualInvoice = handlerUnderTest.getById(invoice.getId());

        assertThat(actualInvoice.id()).isEqualTo(invoice.getId());
        assertThat(actualInvoice.businessPartnerId()).isEqualTo(invoice.getBusinessPartnerId());
        assertThat(actualInvoice.businessPartner()).isEqualTo(businessPartner.getName());
        assertThat(actualInvoice.intermediaryBusinessPartner()).isNull();
        assertThat(actualInvoice.items()).hasSize(invoice.getInvoiceItems().size());
    }

    @Test
    void whenInvoiceHasExternalRecipient_thenReturnRecipientNameAndNoBusinessPartnerId() {
        final Invoice invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .businessPartnerId(null)
                .externalRecipient(ExternalInvoiceRecipient.createNew(
                        "Max Muster", "Bahnhofstrasse", "12a", "Bern", "3003", "CH", "de"))));

        final var actualInvoice = handlerUnderTest.getById(invoice.getId());

        assertThat(actualInvoice.businessPartner()).isEqualTo("Max Muster");
        assertThat(actualInvoice.businessPartnerId()).isNull();
        assertThat(actualInvoice.intermediaryBusinessPartner()).isNull();
    }

    @Test
    void whenInvoiceHasIntermediaryBusinessPartner_thenReturnIntermediaryName() {
        final BusinessPartner intermediaryBusinessPartner = storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("intermediary_bp")));
        final Invoice invoice = InvoiceGenerator.generate(i -> i.intermediaryBusinessPartnerId(intermediaryBusinessPartner.getId()));
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id(invoice.getBusinessPartnerId())));
        storageHelper.store(invoice);

        final var actualInvoice = handlerUnderTest.getById(invoice.getId());

        assertThat(actualInvoice.intermediaryBusinessPartner()).isEqualTo(intermediaryBusinessPartner.getName());
        assertThat(actualInvoice.intermediaryBusinessPartnerId()).isEqualTo("intermediary_bp");
    }

    @Test
    void whenInvoiceNotFound_thenThrowEntityNotFoundException() {
        assertThrows(EntityNotFoundException.class, () -> handlerUnderTest.getById(UUID.randomUUID()));
    }

    @Test
    void whenRegisteredBusinessPartnerNotFound_thenThrowBusinessPartnerNotFoundException() {
        final Invoice invoice = storageHelper.store(InvoiceGenerator.generate(i -> i.businessPartnerId("unknown_bp")));

        assertThrows(BusinessPartnerNotFoundException.class, () -> handlerUnderTest.getById(invoice.getId()));
    }
}
