package ch.admin.bazg.prezius.billing.adapter.out.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("adapter.chartera-output")
record CharteraOutputRestProperties(

        @NotBlank String uiBaseUrl
) {
}
