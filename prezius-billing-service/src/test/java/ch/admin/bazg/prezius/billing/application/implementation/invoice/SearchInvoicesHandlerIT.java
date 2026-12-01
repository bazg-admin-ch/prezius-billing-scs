package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SearchInvoicesUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.service.search.InvoiceSearchService;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.InvoiceDetails;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.quadrel.filter.QdFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchInvoicesHandlerIT {

    @Mock
    private InvoiceSearchService invoiceSearchService;
    @Mock
    private GetDocumentDeeplinkPort getDocumentDeeplinkPort;

    @InjectMocks
    private SearchInvoicesHandler handlerUnderTest;

    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void whenInvoicesAreFoundAndInvoiceHasExternalInvoiceDocumentId_thenReturnWithInvoiceDocumentDeeplink() {
        final var externalInvoiceDocumentId = "externalInvoiceDocumentId";
        final var mockDocumentLink = "https://chartera-output-mock-link";
        when(getDocumentDeeplinkPort.getInvoiceDocumentLink(any())).thenReturn(mockDocumentLink);
        final var firstInvoiceDetails = new InvoiceDetails(InvoiceGenerator.generate(i -> i.externalInvoiceDocumentId(externalInvoiceDocumentId)), businessPartnerGenerator.generate(), null);
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(any(), any(), anyString())).thenReturn(List.of(firstInvoiceDetails));
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of());
        final var searchString = "businessId";
        final var input = new SearchInvoicesUseCase.Input(authInfo, qdFilter, searchString);

        final var result = handlerUnderTest.search(input);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().invoiceDetails()).isEqualTo(firstInvoiceDetails);
        assertThat(result.getFirst().invoiceDocumentDeeplink()).isEqualTo(mockDocumentLink);
        verify(invoiceSearchService).searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, searchString);
        verify(getDocumentDeeplinkPort).getInvoiceDocumentLink(externalInvoiceDocumentId);
    }

    @Test
    void whenInvoicesAreFoundAndInvoiceHasNoExternalInvoiceDocumentId_thenReturnWithoutInvoiceDocumentDeeplink() {
        final var firstInvoiceDetails = new InvoiceDetails(InvoiceGenerator.generate(i -> i.externalInvoiceDocumentId(null)), businessPartnerGenerator.generate(), null);
        when(invoiceSearchService.searchByAuthInfoFilterAndBusinessId(any(), any(), anyString())).thenReturn(List.of(firstInvoiceDetails));
        final var authInfo = AuthorizationInfo.createCanAccessAll();
        final var qdFilter = new QdFilter(List.of());
        final var searchString = "businessId";
        final var input = new SearchInvoicesUseCase.Input(authInfo, qdFilter, searchString);

        final var result = handlerUnderTest.search(input);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().invoiceDetails()).isEqualTo(firstInvoiceDetails);
        assertThat(result.getFirst().invoiceDocumentDeeplink()).isNull();
        verify(invoiceSearchService).searchByAuthInfoFilterAndBusinessId(authInfo, qdFilter, searchString);
        verify(getDocumentDeeplinkPort, never()).getInvoiceDocumentLink(any());
    }

}
