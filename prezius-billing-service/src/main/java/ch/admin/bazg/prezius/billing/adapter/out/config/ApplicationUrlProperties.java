package ch.admin.bazg.prezius.billing.adapter.out.config;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@ConfigurationProperties(prefix = "application-urls")
@Validated
record ApplicationUrlProperties(
        @NotNull URI rootUrl
) {
}
