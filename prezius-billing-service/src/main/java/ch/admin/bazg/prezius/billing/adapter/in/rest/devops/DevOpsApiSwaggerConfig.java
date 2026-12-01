package ch.admin.bazg.prezius.billing.adapter.in.rest.devops;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class DevOpsApiSwaggerConfig {

    @Bean
    GroupedOpenApi devOpsApi() {
        return GroupedOpenApi.builder()
                             .group("- DevOps API")
                             .pathsToMatch("/api/devops/**")
                             .packagesToScan(this.getClass().getPackageName())
                             .build();
    }

}
