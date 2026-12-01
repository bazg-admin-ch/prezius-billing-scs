package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysispositionfee;

import java.math.BigDecimal;

record GetAnalysisPositionCostsResponseDto(
    BigDecimal costs,
    boolean isOverriddenByEmployee) {

}
