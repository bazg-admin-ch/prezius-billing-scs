package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(name = "invoice_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(toBuilder = true)
public class InvoiceItem {

    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID billableId;
    private String billableBusinessId;

    @Enumerated(EnumType.STRING)
    private ControlOffice office;

    @Column(name = "business_partner")
    private String businessPartnerId;

    @Column(name = "intermediary_business_partner")
    private String intermediaryBusinessPartnerId;

    @OneToOne(mappedBy = "invoiceItem", cascade = CascadeType.ALL)
    Billing billing;

    LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name="invoice_id")
    Invoice invoice;

    @Transient
    public Tenant getTenant() {
        return Optional.of(office)
                .map(ControlOffice::getTenant)
                .orElse(null);
    }

    public static InvoiceItem createNew(final String billableBusinessId, final UUID billableId, final Billing billing, final ControlOffice controlOffice,
                                        final String businessPartnerId, final String intermediaryBusinessPartnerId) {
        return new InvoiceItem(
                null,
                billableId, billableBusinessId,
                controlOffice,
                businessPartnerId, intermediaryBusinessPartnerId,
                billing, LocalDateTime.now(),
                null);
    }

    public BigDecimal getTotalCostsWithVat() {
        return Optional.ofNullable(billing)
                .map(Billing::getTotalCostWithVat)
                .orElse(BigDecimal.ZERO);
    }

    public BigDecimal getTotalCostsNoVat() {
        return Optional.ofNullable(billing)
                       .map(Billing::getTotalCostNoVat)
                       .orElse(BigDecimal.ZERO);
    }

    public void updateInvoice(final Invoice invoice) {
        this.invoice = invoice;
    }
}
