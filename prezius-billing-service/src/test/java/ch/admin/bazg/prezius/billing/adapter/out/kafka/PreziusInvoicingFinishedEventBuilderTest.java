package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PreziusInvoicingFinishedEventBuilderTest {

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenOrderBusinessIdIsSet_thenBuildEvent() {
        final var event = PreziusInvoicingFinishedEventBuilder.create()
                                                              .orderBusinessId("oid")
                                                              .idempotenceId("idempotenceId")
                                                              .build();

        assertThat(event.getReferences().getOrderReference().getOrderBusinessId()).isEqualTo("oid");
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo("idempotenceId");
    }

    @Test
    void whenOrderBusinessIdIsNull_thenThrowException() {
        final var builder = PreziusInvoicingFinishedEventBuilder.create()
                                                                .idempotenceId("idempotenceId")
                                                                .orderBusinessId(null);


        assertThrows(AvroMessageBuilderException.class, builder::build);
    }

}
