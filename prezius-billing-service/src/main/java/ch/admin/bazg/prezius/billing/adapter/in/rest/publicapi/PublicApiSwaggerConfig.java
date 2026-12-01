package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PublicApiSwaggerConfig {

    @Bean
    GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                             .group("PUBLIC API")
                             .pathsToMatch("/api/public/**")
                             .packagesToScan(this.getClass().getPackageName())
                             .build();
    }

}
