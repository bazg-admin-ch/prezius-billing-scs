package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface GetManualInvoicePositionsQuery {

    Output query(UUID invoiceId, AuthorizationInfo authorizationInfo);

    record Output(long invoiceVersion, List<Position> positions) {
        public record Position(UUID positionId, FeeRubric feeRubric, BigDecimal costNoVat, BigDecimal costWithVat) {}
    }
}
