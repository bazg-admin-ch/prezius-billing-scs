package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface GetFinalizedAnalysisBillingQuery {

    Output getByOrderId(@NotNull UUID orderId);

    record Output(AnalysisBilling billing, AnalysisFee fee) {}
}
