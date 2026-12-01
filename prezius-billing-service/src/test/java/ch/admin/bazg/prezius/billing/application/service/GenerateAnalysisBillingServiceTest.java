package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerateAnalysisBillingServiceTest {

    @Mock
    private GenerateAnalysisPositionInfoService generateAnalysisPositionInfoService;
    @Mock
    private GetBusinessPartnersLocalPort businessPartnersLocalPort;

    private final AnalysisOrderGenerator analysisOrderGenerator = new AnalysisOrderGenerator();
    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();
    private final AnalysisPositionGenerator analysisPositionGenerator = new AnalysisPositionGenerator();

    @InjectMocks
    private GenerateAnalysisBillingService serviceUnderTest;

    @Test
    void whenOrderAndBusinessPartnerExist_thenReturnGeneratedBilling() {
        final var businessPartner = businessPartnerGenerator.generate();
        final var order = analysisOrderGenerator.generate(o -> o
                .id(UUID.randomUUID())
                .au(true)
                .businessPartnerId(businessPartner.getId()));
        final List<AnalysisPositionInfo> analysisPositionInfoList = List.of(
                AnalysisPositionInfo.createWithoutOverridePrice(analysisPositionGenerator.generate(), BigDecimal.valueOf(2)));
        final var fee = feeGenerator.generateForAnalysis();
        when(generateAnalysisPositionInfoService.generate(order, fee)).thenReturn(analysisPositionInfoList);
        when(businessPartnersLocalPort.getById(businessPartner.getId())).thenReturn(Optional.of(businessPartner));

        final var result = serviceUnderTest.generate(order, fee);

        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(80));
    }

    @Test
    void whenBusinessPartnerDoesNotExist_thenThrowException() {
        final var order = analysisOrderGenerator.generate(o -> o
                .businessPartnerId("abc"));
        final var fee = feeGenerator.generateForAnalysis();
        when(businessPartnersLocalPort.getById(any())).thenReturn(Optional.empty());

        assertThrows(BusinessPartnerNotFoundException.class, () -> serviceUnderTest.generate(order, fee));
    }

    @Test
    void whenIntermediaryPartnerExist_thenUseIntermediaryPartnerToComputeVat() {
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.addressCountry("DE"));
        final var intermediaryBusinessPartner = businessPartnerGenerator.generate(bp -> bp.addressCountry("CH"));
        final var order = analysisOrderGenerator.generate(o -> o
                .id(UUID.randomUUID())
                .au(true)
                .businessPartnerId(businessPartner.getId())
                .intermediaryBusinessPartnerId(intermediaryBusinessPartner.getId()));
        final List<AnalysisPositionInfo> analysisPositionInfoList = List.of(
                AnalysisPositionInfo.createWithoutOverridePrice(analysisPositionGenerator.generate(), BigDecimal.valueOf(2)));
        final var fee = feeGenerator.generateForAnalysis();
        when(generateAnalysisPositionInfoService.generate(order, fee)).thenReturn(analysisPositionInfoList);
        when(businessPartnersLocalPort.getById(businessPartner.getId())).thenReturn(Optional.of(businessPartner));
        when(businessPartnersLocalPort.getById(intermediaryBusinessPartner.getId())).thenReturn(Optional.of(intermediaryBusinessPartner));

        final var result = serviceUnderTest.generate(order, fee);

        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(80));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(86.48));
    }
}