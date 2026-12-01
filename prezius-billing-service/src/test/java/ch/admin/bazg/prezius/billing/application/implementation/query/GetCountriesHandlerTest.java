package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.domain.CountryCode;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GetCountriesHandlerTest {

    private final GetCountriesHandler handlerUnderTest = new GetCountriesHandler();

    @Test
    void getAllCountryCodes_thenReturnAllCountryCodesInEnumOrder() {
        final List<String> expectedCountryCodes = Arrays.stream(CountryCode.values())
                .map(CountryCode::getAlpha2Code)
                .toList();

        assertThat(handlerUnderTest.getAllCountryCodes()).containsExactlyElementsOf(expectedCountryCodes);
    }
}
