package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.search;

import ch.admin.bazg.prezius.billing.api.ui.api.SearchInvoicesApi;
import ch.admin.bazg.prezius.billing.api.ui.model.SearchInvoiceResponseItemDto;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SearchInvoicesUseCase;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import ch.admin.bazg.quadrel.filter.QdFilter;
import ch.admin.bazg.quadrel.spring.filter.QueryStringToQdFilterConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
class SearchInvoicesUiRestController implements SearchInvoicesApi {

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final SearchInvoicesUseCase searchInvoicesUseCase;
    private final SearchInvoicesResponseMapper searchInvoicesResponseMapper;
    private final QueryStringToQdFilterConverter queryStringToQdFilterConverter;

    private static final String PHRASE_PREFIX = "phrase$";

    @Override
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<List<SearchInvoiceResponseItemDto>> searchInvoices(final String filter, final String search) {
        final QdFilter qdFilter = filter != null && !filter.isBlank()
                ? queryStringToQdFilterConverter.convert(filter)
                : new QdFilter(List.of());
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "read");
        final var strippedSearch = search != null && search.startsWith(PHRASE_PREFIX)
                ? search.substring(PHRASE_PREFIX.length())
                : search;
        final var foundInvoiceOutputItems = searchInvoicesUseCase.search(new SearchInvoicesUseCase.Input(authorizationInfo, qdFilter, strippedSearch));
        return ResponseEntity.ok(searchInvoicesResponseMapper.toResponseDtoList(foundInvoiceOutputItems));
    }
}
