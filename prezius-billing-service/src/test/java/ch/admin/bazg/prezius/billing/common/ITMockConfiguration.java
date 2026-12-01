package ch.admin.bazg.prezius.billing.common;

import ch.admin.bazg.prezius.billing.BillingServiceApplication;
import ch.admin.bazg.prezius.billing.adapter.out.kafka.KafkaMessageAdapter;
import ch.admin.bazg.prezius.billing.common.mocks.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.messaging.kafka.KafkaConfiguration;
import ch.admin.bit.jeap.messaging.kafka.KafkaConsumerConfiguration;
import ch.admin.bit.jeap.messaging.kafka.serde.confluent.config.ConfluentSchemaRegistryAutoConfiguration;
import ch.admin.bit.jeap.messaging.transactionaloutbox.messaging.OutboxMessagingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.OutboxConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import ch.admin.bit.jeap.messaging.transactionaloutbox.scheduling.OutboxSchedulingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.transaction.OutboxTransactionConfig;
import ch.admin.bit.jeap.security.restclient.JeapOAuth2RestClientBuilderFactory;
import org.apache.kafka.clients.NetworkClient;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.client.RestClient;

import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_JEAPRESTCLIENT;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_KAFKA;
import static ch.admin.bazg.prezius.billing.common.mocks.MockProfiles.MOCK_MESSAGESENDER;

@Configuration
@EnableAutoConfiguration(exclude = {
        OutboxSchedulingConfig.class,
        OutboxTransactionConfig.class,
        OutboxMessagingConfig.class,
        OutboxConfig.class,
        ConfluentSchemaRegistryAutoConfiguration.class,
        KafkaAutoConfiguration.class,
        KafkaConfiguration.class,
        KafkaConsumerConfiguration.class
})
@Import(BillingServiceApplication.class)
public class ITMockConfiguration {

    @Bean
    @Primary
    @Profile(MOCK_MESSAGESENDER)
    public KafkaMessageAdapter kafkaMessageAdapter() {
        return Mockito.mock();
    }

    @Bean
    @Primary
    @Profile(MOCK_MESSAGESENDER)
    public TransactionalOutbox transactionalOutbox() {
        return Mockito.mock();
    }

    @Bean
    @Primary
    @Profile(MOCK_JEAPRESTCLIENT)
    public JeapOAuth2RestClientBuilderFactory jeapOAuth2RestClientBuilderFactory() {
        return new MockJeapOAuth2RestClientBuilderFactory();
    }

    @Bean
    @Primary
    @Profile(MOCK_JEAPRESTCLIENT)
    public RestClient restClient(final JeapOAuth2RestClientBuilderFactory builderfactory) {
        return builderfactory.createForTokenFromIncomingRequest().build();
    }
}
