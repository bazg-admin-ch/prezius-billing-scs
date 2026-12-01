package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling.HallmarkingBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GenerateHallmarkingBillingService {

    private final GenerateHallmarkingPositionInfoService generateHallmarkingPositionInfoService;
    private final GetBusinessPartnersLocalPort businessPartnersLocalPort;

    public HallmarkingBilling generate(final HallmarkingOrder hallmarkingOrder, final HallmarkingFee storedHallmarkingFee) {
        final var hallmarkingPositionInfos = generateHallmarkingPositionInfoService.generate(hallmarkingOrder);
        final BusinessPartner businessPartner = businessPartnersLocalPort.getById(hallmarkingOrder.businessPartnerId()).orElseThrow();

        return HallmarkingBillingCalculationService.calculate(hallmarkingOrder, storedHallmarkingFee, hallmarkingPositionInfos, businessPartner);
    }
}
