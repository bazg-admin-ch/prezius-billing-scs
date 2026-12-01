package ch.admin.bazg.prezius.billing.adapter.in.frontendconfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/configuration")
@RequiredArgsConstructor
@Slf4j
class GetConfigurationUiRestController {
    private final FrontendConfigProperties frontendConfigProperties;

    @GetMapping
    public ConfigurationDTO getConfiguration() {
        return ConfigurationDTO.builder()
                .applicationUrl(frontendConfigProperties.getApplicationUrl().toString())
                .pamsEnvironment(frontendConfigProperties.getPamsEnvironment())
                .authority(frontendConfigProperties.getAuthority().toString())
                .redirectUrl(frontendConfigProperties.getRedirectUrl().toString())
                .clientId(frontendConfigProperties.getClientId())
                .mockPams(frontendConfigProperties.isMockPams())
                .tokenAwarePatterns(frontendConfigProperties.getTokenAwarePatterns())
                .build();
    }
}
