package ch.admin.bazg.prezius.billing.domain.valueobjects;

import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;

import java.util.List;

public interface AnalysisOrderCostInfo {

    AnalysisType analysisType();
    AnalysisOption analysisOption();
    boolean arbitraryAnalysisNeeded();
    List<AnalysisPosition> positions();
    boolean au();
    boolean ag();
    boolean pt();
    boolean pd();
}
