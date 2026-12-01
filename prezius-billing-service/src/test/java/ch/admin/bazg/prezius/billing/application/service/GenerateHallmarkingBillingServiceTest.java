package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPositionInfo;
import ch.admin.bazg.prezius.common.domain.order.Invoicing;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerateHallmarkingBillingServiceTest {

    @Mock
    private GenerateHallmarkingPositionInfoService generateHallmarkingPositionInfoService;
    @Mock
    private GetBusinessPartnersLocalPort businessPartnersLocalPort;

    private final HallmarkingOrderGenerator hallmarkingOrderGenerator = new HallmarkingOrderGenerator();
    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @InjectMocks
    private GenerateHallmarkingBillingService serviceUnderTest;

    @Test
    void whenOrderAndHallmarkingsExist_thenReturnGeneratedBilling() {
        final var businessPartner = businessPartnerGenerator.generate();
        final var order = hallmarkingOrderGenerator.generate(o -> o
                .orderId(UUID.randomUUID())
                .businessPartnerId(businessPartner.getId())
                .invoicing(Invoicing.CLIENT_ACCOUNT));
        final List<HallmarkingPositionInfo> hallmarkingPositionInfoList = List.of();
        final var fee = feeGenerator.generateForHallmarking();
        when(generateHallmarkingPositionInfoService.generate(order)).thenReturn(hallmarkingPositionInfoList);
        when(businessPartnersLocalPort.getById(businessPartner.getId())).thenReturn(Optional.of(businessPartner));

        final var result = serviceUnderTest.generate(order, fee);

        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2.00));
    }

}