package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling.AnalysisBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GenerateAnalysisBillingService {

    private final GenerateAnalysisPositionInfoService generateAnalysisPositionInfoService;
    private final GetBusinessPartnersLocalPort businessPartnersLocalPort;

    public AnalysisBilling generate(final AnalysisOrder analysisOrder, final AnalysisFee storedAnalysisFee) {
        final var analysisPositionInfos = generateAnalysisPositionInfoService.generate(analysisOrder, storedAnalysisFee);
        final BusinessPartner businessPartner = getBusinessPartner(analysisOrder.businessPartnerId());

        return AnalysisBillingCalculationService.calculate(analysisOrder, storedAnalysisFee, businessPartner, analysisPositionInfos);
    }

    private BusinessPartner getBusinessPartner(final String businessPartnerId) {
        return businessPartnersLocalPort.getById(businessPartnerId)
                .orElseThrow(() -> new BusinessPartnerNotFoundException(businessPartnerId));
    }
}
