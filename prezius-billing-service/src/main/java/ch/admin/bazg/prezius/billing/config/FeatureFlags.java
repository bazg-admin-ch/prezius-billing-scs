package ch.admin.bazg.prezius.billing.config;

import org.togglz.core.Feature;
import org.togglz.core.annotation.Label;
import org.togglz.core.context.FeatureContext;

public enum FeatureFlags implements Feature {
    @Label("Manual Invoice UI feature flag")
    DFEA_4475_CORRECTION_OF_BILLINGS,

    @Label("External invoices and partial correction")
    DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION,

    @Label("This flag enables feature PREZIUS_3_0")
    PREZIUS_3_0;

    @Override
    public boolean isActive() {
        return FeatureContext.getFeatureManager().isActive(this);
    }

}
