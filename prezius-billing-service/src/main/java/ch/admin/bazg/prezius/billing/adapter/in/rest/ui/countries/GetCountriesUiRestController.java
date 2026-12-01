package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.countries;

import ch.admin.bazg.prezius.billing.api.ui.api.CountriesApi;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetCountriesQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequiredArgsConstructor
class GetCountriesUiRestController implements CountriesApi {

    private final GetCountriesQuery getCountriesQuery;

    @Override
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<Set<String>> getCountries() {
        return ResponseEntity.ok(getCountriesQuery.getAllCountryCodes());
    }
}
