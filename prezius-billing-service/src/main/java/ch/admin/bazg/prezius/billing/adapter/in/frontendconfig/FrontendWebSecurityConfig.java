package ch.admin.bazg.prezius.billing.adapter.in.frontendconfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;

@Configuration
class FrontendWebSecurityConfig {

    @Bean
    SecurityFilterChain frontendSecurityFilterChain(final HttpSecurity http) throws Exception {
        // protect the API
        // allow public access to frontend resources (i.e. non-/api-routes)
        // permit open access to open API docs & swagger ui as they are only enabled on test environments
        final var requestMatcherBuilder = PathPatternRequestMatcher.withDefaults();

        final var apiMatcher = requestMatcherBuilder.matcher("/api/**");
        final var genericApiMatcher = requestMatcherBuilder.matcher("/*-api/**");

        final var combined = new AndRequestMatcher(
                new NegatedRequestMatcher(apiMatcher),
                new NegatedRequestMatcher(genericApiMatcher)
        );

        http.securityMatcher(combined)
                .authorizeHttpRequests(authorizeHttpRequests -> authorizeHttpRequests
                        .anyRequest()
                        .permitAll())
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin));
        return http.build();
    }
}
