package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.report;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import ch.admin.bazg.quadrel.filter.QdFilter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Note: This controller does not implement the generated GetACsvOfAllInvoicesApi interface
 * because it uses reactive streaming (Flux<String>) which is not properly representable in OpenAPI 3.0.
 * The generated interface would use List<String> which would lose streaming capabilities.
 */
@RestController
@RequestMapping("/ui-api/invoices")
@Tag(name = "Get a CSV of all invoices")
@RequiredArgsConstructor
class GenerateInvoiceReportUiRestController {

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final GenerateInvoiceReportUseCase generateInvoiceReportUseCase;
    private final ReportLineResponseMapper reportLineResponseMapper;

    @GetMapping("/report")
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<Flux<String>> generateReport(@RequestParam(required = false) final QdFilter filter) {
        final HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "billing-report.csv");
        final var authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo("billing", "read");

        return ResponseEntity
                .ok()
                .headers(headers)
                .body(getReportLines(filter, authorizationInfo));
    }

    private Flux<String> getReportLines(final QdFilter filter, @NotNull final AuthorizationInfo authorizationInfo) {
        return generateInvoiceReportUseCase.generate(filter, authorizationInfo)
                                           .map(data -> reportLineResponseMapper.toResponseLineString(data).concat("\n"));
    }

}
