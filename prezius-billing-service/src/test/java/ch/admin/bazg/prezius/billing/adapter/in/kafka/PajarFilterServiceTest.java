package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PajarFilterServiceTest {

    private final PajarFilterService serviceUnderTest = new PajarFilterService();

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void given_allPublishersArePrezius_when_shouldProcess_then_returnsTrue() {
        final List<AvroDomainEventPublisher> publishers = List.of(
                buildPublisher("PREZIUS"),
                buildPublisher("PREZIUS")
                                                                 );

        assertThat(serviceUnderTest.shouldProcess(publishers)).isTrue();
    }

    @Test
    void given_noPublisherIsPrezius_when_shouldProcess_then_returnsFalse() {
        final List<AvroDomainEventPublisher> publishers = List.of(
                buildPublisher("OTHER"),
                buildPublisher("ANOTHER")
                                                                 );

        assertThat(serviceUnderTest.shouldProcess(publishers)).isFalse();
    }

    @Test
    void given_mixedPublishers_when_shouldProcess_then_returnsFalse() {
        final List<AvroDomainEventPublisher> publishers = List.of(
                buildPublisher("PREZIUS"),
                buildPublisher("OTHER")
                                                                 );

        assertThat(serviceUnderTest.shouldProcess(publishers)).isFalse();
    }

    @Test
    void given_emptyList_when_shouldProcess_then_returnsTrue() {
        assertThat(serviceUnderTest.shouldProcess(List.of())).isTrue();
    }

    @Test
    void given_publisherSystemIsPrezius_when_shouldProcess_then_returnsTrue() {
        final AvroDomainEventPublisher publisher = buildPublisher("PREZIUS");

        assertThat(serviceUnderTest.shouldProcess(publisher)).isTrue();
    }

    @Test
    void given_publisherSystemIsNotPrezius_when_shouldProcess_then_returnsFalse() {
        final AvroDomainEventPublisher publisher = buildPublisher("OTHER");

        assertThat(serviceUnderTest.shouldProcess(publisher)).isFalse();
    }

    private AvroDomainEventPublisher buildPublisher(final String system) {
        return AvroDomainEventPublisher.newBuilder()
                                       .setSystem(system)
                                       .setService("prezius-scs")
                                       .build();
    }
}
