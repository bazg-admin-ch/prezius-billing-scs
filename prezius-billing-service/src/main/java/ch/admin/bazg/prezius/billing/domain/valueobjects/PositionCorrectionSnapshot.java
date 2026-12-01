package ch.admin.bazg.prezius.billing.domain.valueobjects;

import java.io.Serializable;
import java.util.List;

public record PositionCorrectionSnapshot(
        List<UpdatedPosition> updatedPositions
) implements Serializable {}
