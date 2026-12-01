package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetCountriesQuery;
import ch.admin.bazg.prezius.billing.domain.CountryCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class GetCountriesHandler implements GetCountriesQuery {

    @Override
    public Set<String> getAllCountryCodes() {
        return Arrays.stream(CountryCode.values())
                .map(CountryCode::getAlpha2Code)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
