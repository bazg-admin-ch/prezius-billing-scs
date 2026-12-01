package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetControlOfficesHandlerIT extends ITBase {

    private final GetControlOfficesHandler handlerUnderTest;

    @Test
    void getOffices() {
        assertThat(handlerUnderTest.getAllControlOffices()).isEqualTo(Arrays.stream(ControlOffice.values()).toList());
    }
}
