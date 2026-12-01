package ch.admin.bazg.prezius.billing.common;

import ch.admin.bazg.prezius.billing.adapter.out.jpa.AnalysisFeeRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.HallmarkingFeeRepository;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceRepository;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@Component
public class StorageHelper {

    private final InvoiceItemRepository invoiceItemRepository;
    private final InvoiceRepository invoiceRepository;
    private final BusinessPartnerRepository businessPartnerRepository;
    private final HallmarkingFeeRepository hallmarkingFeeRepository;
    private final AnalysisFeeRepository analysisFeeRepository;

    @Transactional
    public Invoice store(final Invoice invoice) {
        if (invoice == null){
            return null;
        }
        final List<InvoiceItem> invoiceItems = invoice.getInvoiceItems();
        invoiceItems.forEach(item -> {
            store(item);
            item.updateInvoice(invoice);
        });

        return this.invoiceRepository.save(invoice);
    }

    @Transactional
    public InvoiceItem store(final InvoiceItem invoiceItem) {
        if (invoiceItem == null) {
            return null;
        }
        if (invoiceItem.getBilling() != null) {
            invoiceItem.getBilling().updateInvoiceItem(invoiceItem);
            invoiceItem.getBilling().getBillingPositions().forEach(position -> position.updateBilling(invoiceItem.getBilling()));
        }

        return this.invoiceItemRepository.save(invoiceItem);
    }

    @Transactional
    public List<InvoiceItem> store(final List<InvoiceItem> invoiceItems) {
        if (invoiceItems == null) {
            return List.of();
        }
        return invoiceItems.stream()
                .map(this::store)
                .toList();
    }

    @Transactional
    public BusinessPartner store(final BusinessPartner businessPartner) {
        return businessPartnerRepository.save(businessPartner);
    }

    @Transactional
    public HallmarkingFee store(final HallmarkingFee hallmarkingFee) {
        if (hallmarkingFee == null) {
            return null;
        }
        return hallmarkingFeeRepository.save(hallmarkingFee);
    }

    @Transactional
    public AnalysisFee store(final AnalysisFee analysisFee) {
        if (analysisFee == null) {
            return null;
        }
        if (analysisFee.getAnalysisPositionFees() != null) {
            analysisFee.getAnalysisPositionFees().forEach(positionFee -> positionFee.updateAnalysisFee(analysisFee));
        }

        return analysisFeeRepository.save(analysisFee);
    }

}
