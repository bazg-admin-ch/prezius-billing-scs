package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("prezius")
record NotificationProperties(
        @NotNull Integer applicationId,
        @NotBlank String businessPartnerRole
) {}