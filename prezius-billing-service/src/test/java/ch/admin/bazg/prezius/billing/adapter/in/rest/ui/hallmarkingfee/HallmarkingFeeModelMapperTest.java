package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingfee;

import ch.admin.bazg.prezius.billing.api.ui.model.HallmarkingFeeUpdateRequestDto;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {HallmarkingFeeModelMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class HallmarkingFeeModelMapperTest {

    private final HallmarkingFeeModelMapper mapperUnderTest;

    @Test
    void toModel_whenCalled_thenReturnMapped() {
        final HallmarkingFeeUpdateRequestDto requestDto = HallmarkingFeeUpdateRequestDto.builder()
                .additionalContractFee(BigDecimal.ONE)
                .onSiteControlHallmarkingFeeHours(BigDecimal.ONE)
                .transferFixedPrice(true)
                .packingFeeHours(BigDecimal.ONE)
                .onSiteTransferFeeHours(BigDecimal.ONE)
                .build();

        final var mapped = mapperUnderTest.toModel(requestDto);

        assertThat(mapped.getAdditionalContractFee()).isEqualTo(requestDto.getAdditionalContractFee());
        assertThat(mapped.getOnSiteControlHallmarkingFeeHours()).isEqualTo(requestDto.getOnSiteControlHallmarkingFeeHours());
        assertThat(mapped.isTransferFeePackageActivated()).isEqualTo(requestDto.getTransferFixedPrice());
        assertThat(mapped.getPackingFeeHours()).isEqualTo(requestDto.getPackingFeeHours());
        assertThat(mapped.getOnSiteTransferFeeHours()).isEqualTo(requestDto.getOnSiteTransferFeeHours());
    }
}