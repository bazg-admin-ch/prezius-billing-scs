package ch.admin.bazg.prezius.billing.properties;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@ConfigurationProperties(prefix = "prezius-urls")
@Validated
public record PreziusServicesUrlProperties(
        @NotNull URI analysisServiceRootUrl,
        @NotNull URI orderServiceRootUrl,
        @NotNull URI reportingServiceRootUrl,
        @NotNull URI applicationServiceRootUrl,
        @NotNull URI matchmakingServiceRootUrl,
        @NotNull URI registerServiceRootUrl,
        @NotNull URI auditServiceRootUrl
) {}