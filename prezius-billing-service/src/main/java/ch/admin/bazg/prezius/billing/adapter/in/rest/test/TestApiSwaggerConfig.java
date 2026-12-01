package ch.admin.bazg.prezius.billing.adapter.in.rest.test;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TestApiSwaggerConfig {

    @Bean
    GroupedOpenApi testApi() {
        return GroupedOpenApi.builder()
                             .group("- Test API")
                             .pathsToMatch("/test-api/**")
                             .packagesToScan(this.getClass().getPackageName())
                             .build();
    }

}
