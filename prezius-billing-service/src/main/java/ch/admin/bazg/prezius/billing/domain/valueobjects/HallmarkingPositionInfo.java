package ch.admin.bazg.prezius.billing.domain.valueobjects;

import lombok.Builder;

import java.util.List;

@Builder
public record HallmarkingPositionInfo(
        HallmarkingPosition position,
        int notContestedPieceCount,
        int notContestedBatchCount,
        List<Hallmarking> hallmarkings) {}
