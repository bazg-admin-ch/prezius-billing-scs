package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.application.inputvalidators.ValidatePackingFeeHours;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.UUID;

@Validated
public interface UpdateAnalysisFeePackingHoursUseCase {

    AnalysisFee update(UUID id, @ValidatePackingFeeHours BigDecimal packingFeeHours, AuthorizationInfo authorizationInfo);
}
