package ch.admin.bazg.prezius.billing.adapter.in.frontendconfig;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
class ConfigurationDTO {
    String authority;
    String applicationUrl;
    String clientId;
    String redirectUrl;
    boolean mockPams;
    String pamsEnvironment;
    List<String> tokenAwarePatterns;
}
