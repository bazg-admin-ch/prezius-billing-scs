package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.correct;

import ch.admin.bazg.prezius.billing.api.ui.model.CorrectManualInvoiceRequestDto;
import ch.admin.bazg.prezius.billing.api.ui.model.NewManualInvoicePositionDto;
import ch.admin.bazg.prezius.billing.api.ui.model.UpdatedManualInvoicePositionDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CorrectManualInvoiceUseCase;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = {CorrectManualInvoiceRequestMapperImpl.class})
class CorrectManualInvoiceRequestMapperTest {

    @Autowired
    private CorrectManualInvoiceRequestMapper mapper;

    @Test
    void givenValidRequestDto_whenToUseCaseInput_thenMapAllFieldsCorrectly() {
        final UUID invoiceId = UUID.randomUUID();
        final UUID positionId = UUID.randomUUID();
        final AuthorizationInfo authorizationInfo = AuthorizationInfo.createCanAccessAll();

        final CorrectManualInvoiceRequestDto requestDto = new CorrectManualInvoiceRequestDto(
                3L,
                List.of(new UpdatedManualInvoicePositionDto(positionId, new BigDecimal("125.50"))),
                List.of(new NewManualInvoicePositionDto(
                        ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric.HALLMARKING,
                        new BigDecimal("45.00")))
        );

        final CorrectManualInvoiceUseCase.Input result = mapper.toUseCaseInput(invoiceId, requestDto, authorizationInfo, true);

        assertThat(result.invoiceId()).isEqualTo(invoiceId);
        assertThat(result.invoiceVersion()).isEqualTo(3L);
        assertThat(result.authorizationInfo()).isEqualTo(authorizationInfo);
        assertThat(result.isBazgEmployee()).isTrue();
        assertThat(result.updatedPositions()).containsExactly(
                new CorrectManualInvoiceUseCase.Input.UpdatedPositionInput(positionId, new BigDecimal("125.50")));
        assertThat(result.newPositions()).containsExactly(
                new CorrectManualInvoiceUseCase.Input.NewPositionInput(FeeRubric.HALLMARKING, new BigDecimal("45.00")));
    }

    @ParameterizedTest
    @EnumSource(ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric.class)
    void givenApiFeeRubric_whenToDomainFeeRubric_thenReturnMatchingDomainEnum(
            final ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric apiFeeRubric) {
        final FeeRubric result = mapper.toDomainFeeRubric(apiFeeRubric);

        assertThat(result).isEqualTo(FeeRubric.valueOf(apiFeeRubric.name()));
    }
}
