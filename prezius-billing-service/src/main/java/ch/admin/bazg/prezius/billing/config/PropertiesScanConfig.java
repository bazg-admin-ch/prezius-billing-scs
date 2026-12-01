package ch.admin.bazg.prezius.billing.config;

import ch.admin.bazg.prezius.billing.BillingServiceApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationPropertiesScan(basePackageClasses = BillingServiceApplication.class)
public class PropertiesScanConfig {
}
